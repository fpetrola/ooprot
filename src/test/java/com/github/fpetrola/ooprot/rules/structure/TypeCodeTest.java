package com.github.fpetrola.ooprot.rules.structure;

import static com.github.fpetrola.ooprot.rules.DominioDePrueba.codigos;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejected;
import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code TYPE_CODE} (E-095, corrida real de la Fase 6): un value object cuyo único dato es un entero que solo toma los
 * valores de sus constantes, y cuyo código se compara consigo mismo o con un literal, es un código de tipo con nombres:
 * los casos no tienen comportamiento propio. Las constantes que varían solo en datos (L-014) no lo son.
 */
class TypeCodeTest {

    @TempDir
    Path raiz;

    private final TypeCode regla = new TypeCode();

    @Test
    void rechazaElEstadoDeEnvioDeLaCorridaRealYPideElStateManual() {
        List<Violation> violaciones = violaciones("EstadoEnvio", estadoCon("""
                public EstadoEnvio avanzarA(EstadoEnvio siguiente) {
                    if (siguiente.etapa != etapa + 1) {
                        throw new IllegalStateException("Transición de estado inválida");
                    }
                    return siguiente;
                }
                """));

        assertThat(codigos(violaciones)).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
        Violation violacion = violaciones.getFirst();
        // Fase 9b, paso 8 (D-090, D-095, D-115): con replaceTypeCodeWithState disponible, TYPE_CODE bloquea.
        assertThat(violacion.blocks()).isTrue();
        assertThat(regla.description().asJsonObject()).containsEntry("severity", "error");
        // Clase nueva: no hay nada que refactorizar; el camino es el State manual (D-095).
        assertThat(DominioDePrueba.guia(violacion)).contains("defineRole", "addImplementor", "estado = estado.siguiente()");
        assertThat(requerido(violacion)).doesNotContain("escalate");
        String sugerida = violacion.<String>describeOn((regla, subcodigo, miembro, evidencia, motivo, refactoring, destino,
                pista) -> String.valueOf(refactoring));
        // La sugerencia es la de smells, que solo ve código que ya está en el dominio.
        assertThat(sugerida).isEqualTo("replaceTypeCodeWithState");
        assertThat(DominioDePrueba.guia(violacion)).contains("etapa", "ASIGNADO", "ENTREGADO", "siguiente.etapa != etapa + 1");
    }

    @Test
    void comoDeudaPreviaPideReplaceTypeCodeWithStateYOfreceEscalate() {
        Violation violacion = violaciones("EstadoEnvio", estadoCon("public boolean esFinal() { return etapa == 3; }"))
                .getFirst().asPreexistingDebt();

        assertThat(violacion.blocks()).isTrue();
        assertThat(requerido(violacion)).contains("replaceTypeCodeWithState", "class", "field", "stateRoleName",
                "removeMethod", "escalate").doesNotContain("addImplementor");
        assertThat(Respuesta.de(new Rejected(new OperationId("probar"), List.of(violacion.asRejection()))).lista(
                "violations").getFirst()).containsEntry("preexisting", true);
    }

    private static String requerido(Violation violacion) {
        return String.valueOf(Respuesta.de(new Rejected(new OperationId("probar"), List.of(violacion.asRejection())))
                .campos().get("required"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esFinal() { return etapa == 3; }",
        "public boolean puedeAvanzarA(EstadoEnvio siguiente) { return siguiente.etapa == etapa + 1; }",
        "public boolean esElMismoPasoQue(EstadoEnvio otro) { return etapa == otro.etapa; }",
        "public boolean esPosteriorA(EstadoEnvio otro) { return this.etapa - otro.etapa > 0; }",
        "public boolean yaSalio() { return etapa >= 2; }",
        "public String describir() { switch (etapa) { case 0: return \"asignado\"; default: return \"otro\"; } }",
        "public String describir() { return switch (etapa) { case 0 -> \"asignado\"; default -> \"otro\"; }; }",
        "public boolean esFinal() { return 3 == (etapa); }"
    })
    void señalaLaIgualdadDelCodigoConsigoMismoLaComparacionConUnLiteralYElSwitch(String operacion) {
        assertThat(codigos(violaciones("EstadoEnvio", estadoCon(operacion)))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    @Test
    void tambienConUnLongOUnCharYConLasConstantesSinPublic() {
        String prioridad = """
                public final class Prioridad {
                    static final Prioridad BAJA = new Prioridad('b');
                    static final Prioridad ALTA = new Prioridad('a');
                    private final char nivel;
                    private Prioridad(char nivel) { this.nivel = nivel; }
                    public boolean esAlta() { return nivel == 'a'; }
                    public boolean equals(Object o) { return o instanceof Prioridad p && p.nivel == nivel; }
                    public int hashCode() { return nivel; }
                }
                """;

        assertThat(codigos(violaciones("Prioridad", prioridad))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    // --- casos legítimos vecinos ---

    @Test
    void lasConstantesQueVarianSoloEnDatosNoSonUnCodigoDeTipo() {
        String urgencia = """
                public final class Urgencia {
                    public static final Urgencia NORMAL = new Urgencia(java.math.BigDecimal.ONE);
                    public static final Urgencia EXPRES = new Urgencia(new java.math.BigDecimal("1.5"));
                    private final java.math.BigDecimal recargo;
                    public Urgencia(java.math.BigDecimal recargo) { this.recargo = recargo; }
                    public java.math.BigDecimal recargar(java.math.BigDecimal costo) { return costo.multiply(recargo); }
                    public boolean equals(Object o) { return o instanceof Urgencia u && u.recargo.equals(recargo); }
                    public int hashCode() { return recargo.hashCode(); }
                }
                """;

        assertThat(violaciones("Urgencia", urgencia)).isEmpty();
    }

    @Test
    void unEnteroQueParametrizaUnCalculoNoEsUnCodigoAunqueTengaConstantes() {
        String recargo = """
                public final class Recargo {
                    public static final Recargo NINGUNO = new Recargo(0);
                    public static final Recargo EXPRES = new Recargo(50);
                    private final int porcentaje;
                    public Recargo(int porcentaje) {
                        if (!(porcentaje >= 0)) { throw new IllegalArgumentException("porcentaje"); }
                        this.porcentaje = porcentaje;
                    }
                    public java.math.BigDecimal aplicarA(java.math.BigDecimal costo) {
                        return costo.multiply(java.math.BigDecimal.valueOf(100 + porcentaje)).movePointLeft(2);
                    }
                    public boolean equals(Object o) { return o instanceof Recargo r && r.porcentaje == porcentaje; }
                    public int hashCode() { return porcentaje; }
                }
                """;

        assertThat(violaciones("Recargo", recargo)).isEmpty();
    }

    @Test
    void unValueObjectQueCalculaYConstruyeOtrosValoresNoEsUnConjuntoCerrado() {
        String cantidad = """
                public final class Cantidad {
                    public static final Cantidad CERO = new Cantidad(0);
                    public static final Cantidad UNA = new Cantidad(1);
                    private final int valor;
                    public Cantidad(int valor) { this.valor = valor; }
                    public Cantidad sumar(Cantidad otra) { return new Cantidad(valor + otra.valor); }
                    public boolean superaA(Cantidad otra) { return valor > otra.valor; }
                    public boolean equals(Object o) { return o instanceof Cantidad c && c.valor == valor; }
                    public int hashCode() { return valor; }
                }
                """;

        assertThat(violaciones("Cantidad", cantidad)).isEmpty();
    }

    /** E-096 (falso positivo de la revisión, guion s50 T5): el código entra en aritmética con un parámetro. */
    @Test
    void unEnteroQueEntraEnAritmeticaConUnParametroEsUnaCantidadAunqueSeCompareConUnLiteral() {
        String descuento = """
                public final class Descuento {
                    public static final Descuento NINGUNO = new Descuento(0);
                    public static final Descuento TOTAL = new Descuento(100);
                    private final int porcentaje;
                    public Descuento(int porcentaje) { this.porcentaje = porcentaje; }
                    public int aplicadoA(int importe) { return importe - importe * porcentaje / 100; }
                    public boolean esTotal() { return porcentaje == 100; }
                    public boolean equals(Object o) { return o instanceof Descuento d && d.porcentaje == porcentaje; }
                    public int hashCode() { return porcentaje; }
                }
                """;

        assertThat(violaciones("Descuento", descuento)).isEmpty();
    }

    /** Guion s50 T2: una escala ordenada compara el orden entre sus valores, sin literales ni aritmética. */
    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esMasUrgenteQue(Prioridad otra) { return nivel > otra.nivel; }",
        "public boolean esMenorQueAlta() { return nivel < ALTA.nivel; }",
        "public boolean alcanza(Prioridad minima) { return this.nivel >= minima.nivel; }"
    })
    void unaEscalaOrdenadaQueSoloComparaElOrdenNoEsUnCodigoDeTipo(String operacion) {
        String prioridad = """
                public final class Prioridad {
                    public static final Prioridad BAJA = new Prioridad(1);
                    public static final Prioridad MEDIA = new Prioridad(2);
                    public static final Prioridad ALTA = new Prioridad(3);
                    private final int nivel;
                    public Prioridad(int nivel) { this.nivel = nivel; }
                    %s
                    public boolean equals(Object o) { return o instanceof Prioridad p && p.nivel == nivel; }
                    public int hashCode() { return nivel; }
                }
                """.formatted(operacion);

        assertThat(violaciones("Prioridad", prioridad)).isEmpty();
    }

    /**
     * Variantes de E-095 que la Fase 9b (paso 9, D-115) cierra en el reconocedor compartido: {@code Integer.compare}
     * contra cero (T13), el {@code new} propio cuyo argumento sale solo del código propio y de literales (T12, la copia y
     * el siguiente), y el código como {@code Integer} (T7).
     */
    @ParameterizedTest
    @ValueSource(strings = {
        // T13: comparar con Integer.compare en lugar de un operador
        "public boolean puedeAvanzarA(EstadoEnvio siguiente) { return Integer.compare(siguiente.etapa, etapa + 1) == 0; }",
        "public boolean esDistintoDe(EstadoEnvio otro) { return 0 != Integer.compare(etapa, otro.etapa); }",
        // T12: una operación que instancia con el código propio
        "public boolean puedeAvanzarA(EstadoEnvio s) { return s.etapa == etapa + 1; } public EstadoEnvio copia() { return new EstadoEnvio(etapa); }",
        "public EstadoEnvio siguiente() { if (etapa == 3) { throw new IllegalStateException(\"fin\"); } return new EstadoEnvio(this.etapa + 1); }"
    })
    void lasVariantesT13YT12DeE095SeSenalan(String operacion) {
        assertThat(codigos(violaciones("EstadoEnvio", estadoCon(operacion)))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    @Test
    void tambienConIntegerT7YConUnAdornoT9() {
        String conInteger = estadoCon("public boolean puedeAvanzarA(EstadoEnvio s) { return s.etapa == etapa + 1; }")
                .replace("private final int etapa;", "private final Integer etapa;");
        String conAdorno = estadoCon("public boolean puedeAvanzarA(EstadoEnvio s) { return s.etapa == etapa + 1; }")
                .replace("private final int etapa;", "private final int etapa;\n    private final String nombre = \"\";");

        assertThat(codigos(violaciones("EstadoEnvio", conInteger))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
        // Tramo 8a (D-136): un segundo campo que ninguna operación lee (solo la igualdad o nadie) es adorno (T9).
        assertThat(codigos(violaciones("EstadoEnvio", conAdorno))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    /** Un segundo campo que una operación usa no es adorno: los casos varían en datos (L-014). */
    @Test
    void unSegundoCampoQueUnaOperacionUsaNoEsAdorno() {
        String conDato = estadoCon("public boolean esFinal() { return etapa == 3; }"
                + " public String rotulo() { return nombre.trim(); }")
                .replace("private final int etapa;", "private final int etapa;\n    private final String nombre = \"\";");

        assertThat(violaciones("EstadoEnvio", conDato)).isEmpty();
    }

    /**
     * Revisión de los pasos 8 en adelante (E-119 a E-121), cerradas en el tramo 8a (D-136): la igualdad por un método de
     * la biblioteca, {@code compare} contra cero con cualquier comparación y el signo de la diferencia.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        // E-119: la igualdad por un método de la biblioteca
        "public boolean puedeAvanzarA(EstadoEnvio s) { return Integer.valueOf(s.etapa).equals(etapa + 1); }",
        "public boolean puedeAvanzarA(EstadoEnvio s) { return java.util.Objects.equals(s.etapa, etapa + 1); }",
        // E-120: Integer.compare contra cero con orden, Long.compare
        "public boolean puedeAvanzarA(EstadoEnvio s) { return !(Integer.compare(s.etapa, etapa + 1) < 0 || Integer.compare(s.etapa, etapa + 1) > 0); }",
        "public boolean puedeAvanzarA(EstadoEnvio s) { return Long.compare(s.etapa, etapa + 1) == 0; }",
        // E-121: el signo de la diferencia
        "public boolean puedeAvanzarA(EstadoEnvio s) { return Integer.signum(s.etapa - etapa - 1) == 0; }"
    })
    void lasVariantesE119AE121SeSenalan(String operacion) {
        assertThat(codigos(violaciones("EstadoEnvio", estadoCon(operacion)))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    /**
     * Tramo 8a (D-136, T10 y E-095 resto): si el constructor acota el código por los dos lados y las constantes cubren el
     * rango, toda instancia es una de las constantes, así que ningún {@code new} propio abre el conjunto, tenga el
     * argumento que tenga: una fábrica desde un parámetro, el código de otra instancia o una cuenta.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esFinal() { return etapa == 3; } public EstadoEnvio junto(EstadoEnvio otro) { return new EstadoEnvio(etapa + otro.etapa); }",
        "public boolean esFinal() { return etapa == 3; } public EstadoEnvio en(int paso) { return new EstadoEnvio(paso); }",
        "public boolean esFinal() { return etapa == 3; } public EstadoEnvio doble() { return new EstadoEnvio(etapa * 2); }",
        "public boolean esFinal() { return etapa == 3; } public static EstadoEnvio enEtapa(int etapa) { return new EstadoEnvio(etapa); }"
    })
    void conElConstructorAcotadoYCubiertoNingunNewPropioAbreElConjunto(String operacion) {
        assertThat(codigos(violaciones("EstadoEnvio", estadoCon(operacion)))).containsExactly("TYPE_CODE/ORDINAL_CONSTANTS");
    }

    /** Sin las dos cotas en el constructor, o con constantes que no cubren el rango, el {@code new} desde un parámetro sigue abriéndolo. */
    @ParameterizedTest
    @ValueSource(strings = {"etapa <= 3", "etapa >= 0"})
    void sinLasDosCotasLaFabricaSigueAbriendoElConjunto(String invarianteQueQueda) {
        String quitada = invarianteQueQueda.equals("etapa <= 3") ? "etapa >= 0" : "etapa <= 3";
        String fuente = estadoCon("public boolean esFinal() { return etapa == 3; } public static EstadoEnvio enEtapa(int e) { return new EstadoEnvio(e); }")
                .replace("        if (!(" + quitada + ")) {\n            throw new IllegalArgumentException(\"EstadoEnvio: no se cumple " + quitada + "\");\n        }\n", "");
        String sinCobertura = estadoCon("public boolean esFinal() { return etapa == 3; } public static EstadoEnvio enEtapa(int e) { return new EstadoEnvio(e); }")
                .replace("    public static final EstadoEnvio RETIRADO = new EstadoEnvio(1);\n", "");

        assertThat(fuente).doesNotContain("no se cumple " + quitada);
        assertThat(violaciones("EstadoEnvio", fuente)).isEmpty();
        assertThat(violaciones("EstadoEnvio", sinCobertura)).isEmpty();
    }

    @Test
    void conUnaSolaConstanteOSinConstantesNoHayCodigo() {
        String unaSola = estadoCon("public boolean esFinal() { return etapa == 3; }")
                .replace("    public static final EstadoEnvio RETIRADO = new EstadoEnvio(1);\n", "")
                .replace("    public static final EstadoEnvio EN_CAMINO = new EstadoEnvio(2);\n", "")
                .replace("    public static final EstadoEnvio ENTREGADO = new EstadoEnvio(3);\n", "");

        assertThat(violaciones("EstadoEnvio", unaSola)).isEmpty();
    }

    @Test
    void lasComparacionesDeLaIgualdadYDeLasInvariantesNoCuentan() {
        assertThat(violaciones("EstadoEnvio", estadoCon("public EstadoEnvio confirmar() { return this; }"))).isEmpty();
    }

    @Test
    void noJuzgaConceptosNiEnums() {
        assertThat(DominioDePrueba.con(raiz, Map.of(
                "Turno", "/** Atiende. */\npublic class Turno {\n    public static final Turno PRIMERO = new Turno(0);\n"
                        + "    public static final Turno SEGUNDO = new Turno(1);\n    private int numero;\n"
                        + "    public Turno(int numero) { this.numero = numero; }\n"
                        + "    public boolean esPrimero() { return numero == 0; }\n}\n",
                "Palo", "public enum Palo {\n    ESPADA, BASTO\n}\n")).violaciones("Turno", regla)).isEmpty();
    }

    /** El value object de la corrida real, con la operación dada (la igualdad y las invariantes comparan el código). */
    private static String estadoCon(String operacion) {
        return """
                public final class EstadoEnvio {
                    public static final EstadoEnvio ASIGNADO = new EstadoEnvio(0);
                    public static final EstadoEnvio RETIRADO = new EstadoEnvio(1);
                    public static final EstadoEnvio EN_CAMINO = new EstadoEnvio(2);
                    public static final EstadoEnvio ENTREGADO = new EstadoEnvio(3);
                    private final int etapa;

                    public EstadoEnvio(int etapa) {
                        if (!(etapa >= 0)) {
                            throw new IllegalArgumentException("EstadoEnvio: no se cumple etapa >= 0");
                        }
                        if (!(etapa <= 3)) {
                            throw new IllegalArgumentException("EstadoEnvio: no se cumple etapa <= 3");
                        }
                        this.etapa = etapa;
                    }

                    %s

                    public boolean equals(Object objeto) {
                        return objeto instanceof EstadoEnvio comparado && this.etapa == comparado.etapa;
                    }

                    public int hashCode() {
                        return java.util.Objects.hash(this.etapa);
                    }
                }
                """.formatted(operacion);
    }

    private List<Violation> violaciones(String clase, String codigo) {
        return DominioDePrueba.con(raiz, Map.of(clase, codigo)).violaciones(clase, regla);
    }
}
