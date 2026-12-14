package com.github.fpetrola.ooprot.rules.structure;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code TYPE_FLAG} (E-107, E-112; D-100 revisada en D-104, provisoria): un implementador que contesta un mensaje de
 * su rol sin parámetros con una constante ({@code esTarjeta() { return true; }}) le da al cliente una bandera para
 * preguntar el tipo. Es una señal {@code human_review}: la misma forma es honesta en un predicado de estado
 * ({@code admiteCambios() { return false; }} en un estado terminal). Las constantes disfrazadas se pliegan.
 */
class TypeFlagTest {

    @TempDir
    Path raiz;

    private final TypeFlag regla = new TypeFlag();

    @ParameterizedTest
    @ValueSource(strings = {
        "return true;", "return !false;", "return (boolean) true;", "return Boolean.TRUE;", "return Boolean.valueOf(true);",
        "return 1 == 1;", "return \"tarjeta\".isEmpty();", "return this != null;", "return equals(this);",
        "return this.equals(this);", "return limite.equals(limite);", "return new Object() != null;",
        "return limite != null ? true : true;", "assert true;\nreturn true;", "{\n    return true;\n}",
        "if (limite.cubre(Dinero.CERO)) {\n    return true;\n}\nreturn true;", "boolean si = true;\nreturn si;",
        "return siempre();",
        // tramo 8a (D-137): el resto de E-112
        "return java.util.List.of().isEmpty();",
        "java.util.function.BooleanSupplier s = () -> true;\nreturn s.getAsBoolean();"
    })
    void unaRespuestaConstanteAUnMensajeDelRolEsUnaSenal(String cuerpo) {
        List<Violation> violaciones = violaciones(cuerpo);

        assertThat(codigos(violaciones)).as(cuerpo).containsExactly("TYPE_FLAG/CONSTANT_ANSWER");
        assertThat(violaciones.getFirst().blocks()).isFalse();
        assertThat(regla.description().asJsonObject()).containsEntry("severity", "human_review");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("esTarjeta", "predicado de estado");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "return limite.cubre(Dinero.CERO);", "return !limite.cubre(Dinero.CERO);",
        "boolean si = limite.cubre(Dinero.CERO);\nreturn si;"
    })
    void unaRespuestaQueMiraAlObjetoOQueNoSePliegaNoSeSenala(String cuerpo) {
        assertThat(violaciones(cuerpo)).as(cuerpo).isEmpty();
    }

    @Test
    void sinOverrideOConParametrosOEnMetodosDeObjectNoSeSenala() {
        Map<String, String> clases = dominio("""
                public boolean esTarjeta() {
                    return limite.cubre(Dinero.CERO);
                }
                """);
        clases.put("Otra", """
                /** Paga con otra cosa. */
                public final class Otra implements MedioDePago {
                    @Override
                    public boolean esTarjeta() {
                        return Dinero.CERO.cubre(Dinero.CERO);
                    }

                    public boolean vigente() {
                        return true;
                    }

                    @Override
                    public int hashCode() {
                        return 1;
                    }

                    @Override
                    public boolean equals(Object otro) {
                        return false;
                    }
                }
                """);

        assertThat(DominioDePrueba.con(raiz, clases).violaciones("Otra", regla)).isEmpty();
    }

    private List<Violation> violaciones(String cuerpo) {
        return DominioDePrueba.con(raiz, dominio("""
                @Override
                public boolean esTarjeta() {
                    %s
                }
                """.formatted(cuerpo.replace("\n", "\n    ")))).violaciones("Tarjeta", regla);
    }

    private static Map<String, String> dominio(String metodo) {
        Map<String, String> clases = new LinkedHashMap<>();
        clases.put("Dinero", """
                import java.math.BigDecimal;

                public record Dinero(BigDecimal monto) {
                    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);

                    public boolean cubre(Dinero otro) {
                        return monto.compareTo(otro.monto) >= 0;
                    }
                }
                """);
        clases.put("MedioDePago", """
                /** Paga una compra. */
                public interface MedioDePago {
                    boolean esTarjeta();
                }
                """);
        clases.put("Tarjeta", """
                /** Paga con crédito. */
                public final class Tarjeta implements MedioDePago {
                    private final Dinero limite;

                    public Tarjeta(Dinero limite) {
                        this.limite = limite;
                    }

                    %s

                    private boolean siempre() {
                        return true;
                    }
                }
                """.formatted(metodo.replace("\n", "\n    ")));
        return clases;
    }
}
