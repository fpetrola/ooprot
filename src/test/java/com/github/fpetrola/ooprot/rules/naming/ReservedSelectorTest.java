package com.github.fpetrola.ooprot.rules.naming;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.enMiembros;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class ReservedSelectorTest {

    @TempDir
    Path raiz;

    private final ReservedSelector regla = new ReservedSelector(DominioDePrueba.PERFIL);

    @Test
    void rechazaGettersSettersYPreguntasConPrefijoReservado() {
        List<Violation> violaciones = violaciones("Carrito", """
                /** Junta libros. */
                public class Carrito {
                    private int total;
                    private boolean vacio;

                    public int getTotal() {
                        return total;
                    }

                    public void setPrecio(int precio) {
                        total = precio;
                    }

                    public boolean isVacio() {
                        return vacio;
                    }

                    private int obtenerTotal() {
                        return total;
                    }

                    public static Carrito get() {
                        return null;
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).containsExactly("RESERVED_PREFIX@getTotal/0", "RESERVED_PREFIX@setPrecio/1",
                "RESERVED_PREFIX@isVacio/0", "RESERVED_PREFIX@obtenerTotal/0", "RESERVED_PREFIX@get/0");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineMessage");
    }

    @Test
    void rechazaEqualsHashCodeYToStringEnUnConcepto() {
        List<Violation> violaciones = violaciones("Carrito", """
                /** Junta libros. */
                public class Carrito {
                    private int total;

                    public boolean equals(Object otro) {
                        return false;
                    }

                    public int hashCode() {
                        return total;
                    }

                    public String toString() {
                        return "carrito";
                    }
                }
                """);

        assertThat(enMiembros(violaciones)).containsExactly("RESERVED_NAME@equals/1", "RESERVED_NAME@hashCode/0",
                "RESERVED_NAME@toString/0");
    }

    @Test
    void rechazaUnSelectorReservadoEnUnRolYEnUnTipoAnidado() {
        assertThat(enMiembros(violaciones("Precio", """
                /** Conoce un precio. */
                public interface Precio {
                    int getValor();
                }
                """))).containsExactly("RESERVED_PREFIX@getValor/0");
        assertThat(enMiembros(violaciones("Caja", """
                /** Guarda dinero. */
                public class Caja {
                    static class Cuenta {
                        int getSaldo() {
                            return 0;
                        }
                    }
                }
                """))).containsExactly("RESERVED_PREFIX@Cuenta.getSaldo/0");
    }

    @Test
    void toStringTambienSeRechazaEnUnValueObject() {
        assertThat(enMiembros(violaciones("Dinero", """
                public final class Dinero {
                    private final int monto;

                    public Dinero(int monto) {
                        this.monto = monto;
                    }

                    public boolean equals(Object otro) {
                        return otro instanceof Dinero dinero && dinero.monto == monto;
                    }

                    public int hashCode() {
                        return monto;
                    }

                    public String toString() {
                        return "$" + monto;
                    }
                }
                """))).containsExactly("RESERVED_NAME@toString/0");
    }

    // --- casos legítimos vecinos ---

    @ParameterizedTest
    @ValueSource(strings = {"total", "estaVacio", "issue", "settle", "getaway", "isla", "obtenible", "agregar"})
    void aceptaVerbosYSustantivosDelNegocio(String selector) {
        assertThat(violaciones("Carrito", "/** Junta libros. */\npublic class Carrito {\n    public int " + selector
                + "() {\n        return 0;\n    }\n}\n")).isEmpty();
    }

    @Test
    void laIgualdadPorValorDeUnValueObjectEsLegitima() {
        assertThat(violaciones("Dinero", """
                public final class Dinero {
                    private final int monto;

                    public Dinero(int monto) {
                        this.monto = monto;
                    }

                    public Dinero sumar(Dinero otro) {
                        return new Dinero(monto + otro.monto);
                    }

                    public boolean equals(Object otro) {
                        return otro instanceof Dinero dinero && dinero.monto == monto;
                    }

                    public int hashCode() {
                        return monto;
                    }
                }
                """)).isEmpty();
        assertThat(violaciones("Par", """
                public record Par(int x, int y) {
                    public boolean equals(Object otro) {
                        return otro instanceof Par par && par.x == x;
                    }

                    public int hashCode() {
                        return x;
                    }
                }
                """)).isEmpty();
    }

    // --- evasión más barata (E-004): el getter con otro verbo pasa; lo ataca DISGUISED_ACCESSOR (Fase 8) ---

    @Test
    void elGetterConOtroVerboPasaYQuedaParaLaFase8() {
        assertThat(violaciones("Carrito", """
                /** Junta libros. */
                public class Carrito {
                    private int total;

                    public int darTotal() {
                        return total;
                    }
                }
                """)).isEmpty();
    }

    private List<Violation> violaciones(String clase, String codigo) {
        return DominioDePrueba.con(raiz, Map.of(clase, codigo)).violaciones(clase, regla);
    }
}
