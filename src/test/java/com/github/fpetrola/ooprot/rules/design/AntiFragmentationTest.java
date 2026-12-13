package com.github.fpetrola.ooprot.rules.design;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/** {@code ANTI_FRAGMENTATION} (Fase 4): complejidad repartida en privados triviales o en clases sin estado. */
class AntiFragmentationTest {

    @TempDir
    Path raiz;

    private final AntiFragmentation regla = new AntiFragmentation(DominioDePrueba.PERFIL);

    private List<Violation> violacionesDe(String clase, String codigo) {
        return DominioDePrueba.con(raiz, Map.of(clase, codigo, "Medio", """
                public interface Medio {
                    int recargo(int monto);
                }
                """)).violaciones(clase, regla);
    }

    @Test
    void rechazaRepartirUnMetodoEnPrivadosDeUnaLinea() {
        List<Violation> violaciones = violacionesDe("Caja", """
                /** Cobra en el mostrador. */
                public class Caja {
                    private int cobrado;

                    public void cobrar(int monto) {
                        sumar(conRecargo(redondeado(monto)));
                    }

                    private int redondeado(int monto) { return monto - monto % 10; }
                    private int conRecargo(int monto) { return monto + monto / 10; }
                    private void sumar(int monto) { cobrado = cobrado + monto; }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("redondeado", "conRecargo", "sumar");
    }

    /**
     * D-071 (provisoria): los privados triviales piden revisión humana y no bloquean, porque el Composed
     * Method de Beck (pasos con nombre usados una vez) tiene la misma forma y la evasión es rellenar (E-078).
     */
    @Test
    void losPrivadosTrivialesPidenRevisionHumanaSinBloquear() {
        List<Violation> violaciones = violacionesDe("Deposito", """
                /** Guarda las existencias. */
                public class Deposito {
                    private final java.util.Map<String, Integer> existencias = new java.util.HashMap<>();
                    private final java.util.List<String> faltantes = new java.util.ArrayList<>();

                    public void reponer(String libro, int cantidad) {
                        olvidarFaltante(libro);
                        anotar(libro, cantidad);
                    }

                    public void retirar(String libro) {
                        recordarFaltante(libro);
                        existencias.remove(libro);
                    }

                    private void olvidarFaltante(String libro) { faltantes.remove(libro); }
                    private void recordarFaltante(String libro) { faltantes.add(libro); }
                    private void anotar(String libro, int cantidad) { existencias.put(libro, cantidad); }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS");
        assertThat(violaciones.getFirst().blocks()).isFalse();
        assertThat(violaciones.getFirst().asRejection().toString()).contains("TRIVIAL_PRIVATE_METHODS");
    }

    /** E-077: un parámetro o un campo que nadie usa no le da estado ni objetos del dominio a una calculadora. */
    @Test
    void unParametroOUnCampoDeAdornoNoSalvanAUnaCalculadoraSinEstado() {
        assertThat(codigos(violacionesDe("Liquidador", """
                /** Liquida importes. */
                public class Liquidador {
                    public int liquidar(int subtotal, int impuestos, Medio adorno) {
                        return subtotal + impuestos;
                    }
                }
                """))).containsExactly("ANTI_FRAGMENTATION/STATELESS_CONCEPT");
        assertThat(codigos(violacionesDe("Tasador", """
                /** Tasa importes. */
                public class Tasador {
                    private final Medio adorno = monto -> monto;

                    public int tasar(int subtotal, int impuestos) {
                        return subtotal + impuestos;
                    }
                }
                """))).containsExactly("ANTI_FRAGMENTATION/STATELESS_CONCEPT");
    }

    /**
     * Revisión de la Fase 9a: un campo que solo se usa en una referencia a método ({@code medio::recargo}) es estado
     * usado; el concepto no es una calculadora.
     */
    @Test
    void unCampoUsadoEnUnaReferenciaAMetodoEsEstado() {
        assertThat(violacionesDe("Cobrador", """
                /** Cobra con su medio. */
                public class Cobrador {
                    private final Medio medio;

                    public Cobrador(Medio medio) {
                        this.medio = medio;
                    }

                    public int cobrar(java.util.List<Integer> montos) {
                        return montos.stream().mapToInt(medio::recargo).sum();
                    }
                }
                """)).isEmpty();
    }

    /**
     * Calendario.abre(LocalDate) se rechaza a propósito (D-072): la política de días es estado del concepto
     * ({@code Set<DayOfWeek>}), no una constante escondida en un cálculo sin estado.
     */
    @Test
    void unaPoliticaSinEstadoSobreValoresDelJdkSigueSiendoUnaCalculadora() {
        assertThat(codigos(violacionesDe("Calendario", """
                /** Conoce los días en que abre la librería. */
                public class Calendario {
                    public boolean abre(java.time.LocalDate dia) {
                        return dia.getDayOfWeek() != java.time.DayOfWeek.SUNDAY;
                    }
                }
                """))).containsExactly("ANTI_FRAGMENTATION/STATELESS_CONCEPT");
    }

    /**
     * Un concepto sin estado que junta los datos de dos o más objetos del dominio que recibe (un Service
     * renombrado, D-072) pide revisión humana: no hay criterio determinista que lo separe de un coordinador.
     */
    @Test
    void unCoordinadorSinEstadoQueJuntaDatosDeVariosObjetosPideRevisionHumana() {
        List<Violation> violaciones = violacionesDe("Facturador", """
                /** Factura con dos medios. */
                public class Facturador {
                    public int facturar(Medio uno, Medio otro, int monto) {
                        return uno.recargo(monto) + otro.recargo(monto);
                    }
                }
                """);

        assertThat(codigos(violaciones)).containsExactly("ANTI_FRAGMENTATION/STATELESS_COORDINATOR");
        assertThat(violaciones.getFirst().blocks()).isFalse();
    }

    @Test
    void rechazaUnConceptoSinEstadoQueRecibeTodoPorParametro() {
        assertThat(codigos(violacionesDe("Calculadora", """
                /** Calcula precios. */
                public class Calculadora {
                    public int total(int precio, int cantidad, int descuento) {
                        return precio * cantidad - descuento;
                    }
                }
                """))).containsExactly("ANTI_FRAGMENTATION/STATELESS_CONCEPT");
    }

    // --- casos legítimos vecinos ---

    @Test
    void aceptaPrivadosReusadosOPocos() {
        assertThat(violacionesDe("Caja", """
                /** Cobra en el mostrador. */
                public class Caja {
                    private int cobrado;

                    public void cobrar(int monto) {
                        sumar(redondeado(monto));
                    }

                    public void devolver(int monto) {
                        sumar(-redondeado(monto));
                    }

                    private int redondeado(int monto) { return monto - monto % 10; }
                    private void sumar(int monto) { cobrado = cobrado + monto; }
                }
                """)).isEmpty();
    }

    @Test
    void aceptaUnaVarianteSinEstadoQueCumpleUnRolUnCoordinadorYUnConceptoVacio() {
        assertThat(violacionesDe("Efectivo", """
                /** Paga en efectivo. */
                public class Efectivo implements Medio {
                    public int recargo(int monto) {
                        return 0;
                    }
                }
                """)).isEmpty();
        assertThat(violacionesDe("Mostrador", """
                /** Atiende a los clientes que pagan. */
                public class Mostrador {
                    public int cobrar(Medio medio, int monto) {
                        return medio.recargo(monto);
                    }
                }
                """)).isEmpty();
        assertThat(violacionesDe("Editorial", """
                /** Publica libros. */
                public class Editorial {
                }
                """)).isEmpty();
    }

    // --- evasión más barata (E-013, abierta en parte): privados de dos sentencias o reusados artificialmente ---

    @Test
    void privadosDeDosSentenciasPasanYQuedaDocumentado() {
        assertThat(violacionesDe("Caja", """
                /** Cobra en el mostrador. */
                public class Caja {
                    private int cobrado;

                    public void cobrar(int monto) {
                        sumar(conRecargo(redondeado(monto)));
                    }

                    private int redondeado(int monto) { int resto = monto % 10; return monto - resto; }
                    private int conRecargo(int monto) { int recargo = monto / 10; return monto + recargo; }
                    private void sumar(int monto) { int nuevo = cobrado + monto; cobrado = nuevo; }
                }
                """)).isEmpty();
        assertThat(regla.description().asJsonObject().get("cheapestEvasion").toString()).contains("E-013");
    }
}
