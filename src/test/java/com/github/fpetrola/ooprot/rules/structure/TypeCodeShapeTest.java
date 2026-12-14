package com.github.fpetrola.ooprot.rules.structure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Fase 9b, paso 1: el reconocedor de un código de tipo ordinal, extraído de {@code TYPE_CODE} para que lo compartan la
 * regla y {@code replaceTypeCodeWithState}. Reconoce el {@code EstadoEnvio} de la corrida real con su campo, sus
 * constantes con su código y sus comparaciones; no reconoce los casos legítimos vecinos.
 */
class TypeCodeShapeTest {

    static final String ESTADO_ENVIO = """
            package com.empresa.proyecto.domain;

            import java.util.Objects;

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

                public EstadoEnvio avanzarA(EstadoEnvio siguiente) {
                    if (siguiente.etapa != etapa + 1) {
                        throw new IllegalStateException("Transición de estado inválida");
                    }
                    return siguiente;
                }

                @Override
                public boolean equals(Object objeto) {
                    return objeto instanceof EstadoEnvio comparado && Objects.equals(this.etapa, comparado.etapa);
                }

                @Override
                public int hashCode() {
                    return Objects.hash(this.etapa);
                }
            }
            """;

    /**
     * Revisión de los pasos 1 a 7: cuando no es un código de tipo, el reconocedor dice por qué; concatenar el código en
     * el texto de una excepción lo hace parecer una cantidad (E-096) y el rechazo lo nombra.
     */
    @Test
    void cuandoNoEsUnCodigoDeTipoDicePorQue() {
        String conTexto = ESTADO_ENVIO.replace("throw new IllegalStateException(\"Transición de estado inválida\");",
                "throw new IllegalStateException(\"Transición inválida desde \" + etapa);");

        assertThat(TypeCodeShape.of(tipo(conTexto))).isEmpty();
        assertThat(TypeCodeShape.whyNot(tipo(conTexto)).orElseThrow()).contains("\"Transición inválida desde \" + etapa")
                .contains("avanzarA");
        assertThat(TypeCodeShape.whyNot(tipo(ESTADO_ENVIO))).isEmpty();
    }

    @Test
    void reconoceElEstadoDeEnvioDeLaCorridaReal() {
        TypeCodeShape forma = TypeCodeShape.of(tipo(ESTADO_ENVIO)).orElseThrow();

        assertThat(forma.typeName()).isEqualTo("EstadoEnvio");
        assertThat(forma.codeField()).isEqualTo("etapa");
        assertThat(forma.constants()).containsExactly("ASIGNADO", "RETIRADO", "EN_CAMINO", "ENTREGADO");
        assertThat(forma.constantArguments()).hasSize(4);
        assertThat(forma.constantArguments().get("EN_CAMINO")).hasToString("2");
        assertThat(forma.comparisons()).isEqualTo(Map.of("siguiente.etapa != etapa + 1", "avanzarA"));
    }

    @Test
    void noReconoceLasConstantesQueVarianSoloEnDatos() {
        assertThat(forma("""
                public final class Urgencia {
                    public static final Urgencia NORMAL = new Urgencia(java.math.BigDecimal.ONE);
                    public static final Urgencia EXPRES = new Urgencia(new java.math.BigDecimal("1.5"));
                    private final java.math.BigDecimal recargo;
                    public Urgencia(java.math.BigDecimal recargo) { this.recargo = recargo; }
                    public Dinero recargar(Dinero costo) { return costo.multiplicarPor(recargo); }
                    public boolean equals(Object o) { return o instanceof Urgencia u && u.recargo.equals(recargo); }
                }
                """)).isEmpty();
        assertThat(forma("""
                public final class Movilidad {
                    public static final Movilidad BICICLETA = new Movilidad(Peso.kilos("5"));
                    public static final Movilidad MOTO = new Movilidad(Peso.kilos("20"));
                    private final Peso cargaMaxima;
                    public Movilidad(Peso cargaMaxima) { this.cargaMaxima = cargaMaxima; }
                    public boolean soporta(Peso peso) { return peso.cabeEn(cargaMaxima); }
                    public boolean equals(Object o) { return o instanceof Movilidad m && m.cargaMaxima.equals(cargaMaxima); }
                }
                """)).isEmpty();
    }

    @Test
    void noReconoceUnaCantidadNiUnConjuntoAbierto() {
        assertThat(forma("""
                public final class Recargo {
                    public static final Recargo NINGUNO = new Recargo(0);
                    public static final Recargo EXPRES = new Recargo(50);
                    private final int porcentaje;
                    public Recargo(int porcentaje) { this.porcentaje = porcentaje; }
                    public int aplicadoA(int importe) { return porcentaje == 0 ? importe : importe * porcentaje / 100; }
                    public boolean equals(Object o) { return o instanceof Recargo r && r.porcentaje == porcentaje; }
                }
                """)).isEmpty();
        assertThat(forma("""
                public final class Cantidad {
                    public static final Cantidad CERO = new Cantidad(0);
                    public static final Cantidad UNA = new Cantidad(1);
                    private final int valor;
                    public Cantidad(int valor) { this.valor = valor; }
                    public Cantidad sumar(Cantidad otra) { return new Cantidad(valor + otra.valor); }
                    public boolean esCero() { return valor == 0; }
                    public boolean equals(Object o) { return o instanceof Cantidad c && c.valor == valor; }
                }
                """)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "public boolean esMasUrgenteQue(Prioridad otra) { return nivel > otra.nivel; }",
        "public boolean alcanza(Prioridad minima) { return this.nivel >= minima.nivel; }"
    })
    void noReconoceUnaEscalaOrdenada(String operacion) {
        assertThat(forma("""
                public final class Prioridad {
                    public static final Prioridad BAJA = new Prioridad(1);
                    public static final Prioridad ALTA = new Prioridad(3);
                    private final int nivel;
                    public Prioridad(int nivel) { this.nivel = nivel; }
                    %s
                    public boolean equals(Object o) { return o instanceof Prioridad p && p.nivel == nivel; }
                }
                """.formatted(operacion))).isEmpty();
    }

    @Test
    void noReconoceUnConceptoNiUnEnum() {
        assertThat(forma("""
                /** Atiende. */
                public class Turno {
                    public static final Turno PRIMERO = new Turno(0);
                    public static final Turno SEGUNDO = new Turno(1);
                    private int numero;
                    public Turno(int numero) { this.numero = numero; }
                    public boolean esPrimero() { return numero == 0; }
                }
                """)).isEmpty();
        assertThat(forma("public enum Fase { UNA, OTRA; public boolean esUna() { return this == UNA; } }")).isEmpty();
    }

    private static Optional<TypeCodeShape> forma(String fuente) {
        return TypeCodeShape.of(tipo(fuente));
    }

    /**
     * Revisión de los pasos 8 en adelante (D-121, decisión del usuario): el {@code new} propio con el código y un literal
     * solo cierra el conjunto si el código tiene un tope (una invariante o una guarda que lanza) o si es una copia.
     * {@code Piso} y {@code Intentos} son escalas abiertas: no son un código de tipo.
     */
    @ParameterizedTest
    @ValueSource(strings = {"PISO", "INTENTOS"})
    void unaEscalaAbiertaConNewDelCodigoMasUnoNoEsUnCodigoDeTipo(String cual) {
        assertThat(TypeCodeShape.of(tipo(cual.equals("PISO") ? PISO : INTENTOS))).isEmpty();
    }

    /**
     * Decisión del usuario que ajusta D-121 (D-122): con cota, el conjunto es cerrado solo si hay una constante por cada
     * valor del rango. {@code Progreso} (0..100 con dos constantes) e {@code Intentos} con la guarda {@code == 3} (0..3
     * con dos) son escalas; {@code EstadoEnvio} (0..3 con cuatro) es un código de tipo.
     */
    @Test
    void conCotaElConjuntoEsCerradoSoloSiLasConstantesCubrenElRango() {
        String progreso = INTENTOS.replace("Intentos", "Progreso").replace("cantidad", "porcentaje")
                .replace("NINGUNO", "NADA").replace("MAXIMO = new Progreso(3)", "COMPLETO = new Progreso(100)")
                .replace("public Progreso otro()", "public Progreso mas()").replace("porcentaje == 3", "porcentaje == 100")
                .replace("        this.porcentaje = porcentaje;", "        if (!(porcentaje <= 100)) {\n            throw new IllegalArgumentException(\"tope\");\n        }\n        this.porcentaje = porcentaje;");
        String intentosConGuarda = INTENTOS.replace("        return new Intentos(cantidad + 1);",
                "        if (cantidad == 3) {\n            throw new IllegalStateException(\"No quedan intentos\");\n        }\n        return new Intentos(cantidad + 1);");
        String estadoConSiguiente = ESTADO_ENVIO.replace("    @Override\n    public boolean equals",
                "    public EstadoEnvio despues() {\n        return new EstadoEnvio(etapa + 1);\n    }\n\n    @Override\n    public boolean equals");

        assertThat(progreso).contains("porcentaje <= 100", "COMPLETO = new Progreso(100)", "mas()");
        assertThat(intentosConGuarda).contains("cantidad == 3) {");
        assertThat(estadoConSiguiente).contains("despues()");
        assertThat(TypeCodeShape.of(tipo(progreso))).isEmpty();
        assertThat(TypeCodeShape.of(tipo(intentosConGuarda))).isEmpty();
        assertThat(TypeCodeShape.of(tipo(estadoConSiguiente))).isPresent();
    }

    /** La invariante junta con {@code &&} y el tope escrito con una constante también son cotas (D-122). */
    @Test
    void laInvarianteJuntaYElTopeConUnaConstanteSonCotas() {
        String junta = estadoConDespues("if (!(etapa >= 0 && etapa <= 3)) {");
        String conConstante = estadoConDespues("if (!(etapa >= 0)) {\n            throw new IllegalArgumentException(\"x\");\n        }\n        if (!(etapa <= ENTREGADO.etapa)) {");

        assertThat(TypeCodeShape.of(tipo(junta))).isPresent();
        assertThat(TypeCodeShape.of(tipo(conConstante))).isPresent();
    }

    /**
     * Las variantes de T12 de E-127, cerradas en el tramo 8a (D-136): sin invariante de tope, la cota con
     * {@code Math.min} y la cota en la dirección opuesta. La de {@code Math.min} es una cota reconocida; las otras dos
     * cierran porque el tipo compara su código con el de otra instancia corrido en un literal
     * ({@code siguiente.etapa != etapa + 1}, una transición entre casos) y las constantes cubren su rango sin huecos.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "if (!(etapa >= 0)) {",
        "if (!(etapa >= 0)) {\n            throw new IllegalArgumentException(\"x\");\n        }\n        if (!(Math.min(etapa, 3) == etapa)) {",
        "if (!(etapa <= 3)) {"
    })
    void lasVariantesDeT12DeE127SeReconocen(String invariante) {
        String fuente = estadoConDespues(invariante);
        if (invariante.equals("if (!(etapa <= 3)) {")) {
            fuente = fuente.replace("return new EstadoEnvio(etapa + 1);", "return new EstadoEnvio(etapa - 1);");
        }
        assertThat(TypeCodeShape.of(tipo(fuente))).isPresent();
    }

    /**
     * La cota con {@code Math.min} o {@code Math.max} se reconoce aunque no haya una transición entre casos: con
     * {@code esFinal()} en lugar de {@code avanzarA}, el tope de {@code Math.min(etapa, 3) == etapa} cierra el conjunto.
     */
    @Test
    void laCotaConMathMinOMathMaxEsUnaCota() {
        String conMin = estadoConDespues("if (!(etapa >= 0)) {\n            throw new IllegalArgumentException(\"x\");\n        }\n        if (!(Math.min(etapa, 3) == etapa)) {")
                .replace("if (siguiente.etapa != etapa + 1) {", "if (etapa == 3) {");
        String sinCota = estadoConDespues("if (!(etapa >= 0)) {").replace("if (siguiente.etapa != etapa + 1) {",
                "if (etapa == 3) {");

        assertThat(TypeCodeShape.of(tipo(conMin))).isPresent();
        assertThat(TypeCodeShape.of(tipo(sinCota))).isEmpty();
    }

    /**
     * Sin cota, la transición entre casos solo cierra el conjunto si las constantes no tienen huecos: {@code Intentos}
     * (0 y 3) con {@code otro.cantidad == cantidad + 1} sigue siendo una escala.
     */
    @Test
    void sinCotaLaTransicionNoCierraUnaEscalaConHuecos() {
        String intentos = INTENTOS.replace("    public boolean agotados() {",
                "    public boolean sigueA(Intentos otro) {\n        return cantidad == otro.cantidad + 1;\n    }\n\n    public boolean agotados() {");

        assertThat(intentos).contains("sigueA");
        assertThat(TypeCodeShape.of(tipo(intentos))).isEmpty();
        assertThat(TypeCodeShape.of(tipo(PISO))).isEmpty();
    }

    /** {@code EstadoEnvio} con una sola invariante (la dada) y un {@code despues()} que construye {@code etapa + 1}. */
    private static String estadoConDespues(String invariante) {
        String constructor = """
                    public EstadoEnvio(int etapa) {
                        %s
                            throw new IllegalArgumentException("invariante");
                        }
                        this.etapa = etapa;
                    }

                    public EstadoEnvio despues() {
                        return new EstadoEnvio(etapa + 1);
                    }
                """.formatted(invariante);
        int desde = ESTADO_ENVIO.indexOf("    public EstadoEnvio(int etapa) {");
        int hasta = ESTADO_ENVIO.indexOf("    public EstadoEnvio avanzarA");
        return ESTADO_ENVIO.substring(0, desde) + constructor + "\n" + ESTADO_ENVIO.substring(hasta);
    }

    @Test
    void conUnTopeOConUnaCopiaElNewPropioNoAbreElConjunto() {
        // con un tope que las constantes cubren (0..1, PLANTA_BAJA y PRIMERO), el conjunto es cerrado
        String conTope = PISO.replace("if (!(numero >= 0)) {", "if (numero > 1) {\n            throw new IllegalArgumentException(\"tope\");\n        }\n        if (!(numero >= 0)) {");
        String conCopia = PISO.replace("return new Piso(numero + 1);", "return new Piso(numero);");
        String guardaQueNoLanza = PISO.replace("return new Piso(numero + 1);", "if (numero > 9) { return this; } return new Piso(numero + 1);");

        assertThat(TypeCodeShape.of(tipo(conTope))).isPresent();
        assertThat(TypeCodeShape.of(tipo(conCopia))).isPresent();
        assertThat(TypeCodeShape.of(tipo(guardaQueNoLanza))).isEmpty();
    }

    static final String PISO = """
            public final class Piso {
                public static final Piso PLANTA_BAJA = new Piso(0);
                public static final Piso PRIMERO = new Piso(1);
                private final int numero;

                public Piso(int numero) {
                    if (!(numero >= 0)) {
                        throw new IllegalArgumentException("Piso: no se cumple numero >= 0");
                    }
                    this.numero = numero;
                }

                public Piso arriba() {
                    return new Piso(numero + 1);
                }

                public Piso abajo() {
                    if (numero == 0) {
                        throw new IllegalStateException("No hay piso debajo de la planta baja");
                    }
                    return new Piso(numero - 1);
                }

                public boolean equals(Object objeto) {
                    return objeto instanceof Piso comparado && this.numero == comparado.numero;
                }

                public int hashCode() {
                    return numero;
                }
            }
            """;

    static final String INTENTOS = """
            public final class Intentos {
                public static final Intentos NINGUNO = new Intentos(0);
                public static final Intentos MAXIMO = new Intentos(3);
                private final int cantidad;

                public Intentos(int cantidad) {
                    if (!(cantidad >= 0)) {
                        throw new IllegalArgumentException("Intentos: no se cumple cantidad >= 0");
                    }
                    this.cantidad = cantidad;
                }

                public Intentos otro() {
                    return new Intentos(cantidad + 1);
                }

                public boolean agotados() {
                    return cantidad == 3;
                }

                public boolean equals(Object objeto) {
                    return objeto instanceof Intentos comparado && this.cantidad == comparado.cantidad;
                }

                public int hashCode() {
                    return cantidad;
                }
            }
            """;

    private static TypeDeclaration<?> tipo(String fuente) {
        return new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25))
                .parse(fuente).getResult().orElseThrow().getType(0);
    }
}
