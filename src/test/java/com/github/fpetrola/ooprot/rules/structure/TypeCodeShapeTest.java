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

    private static TypeDeclaration<?> tipo(String fuente) {
        return new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25))
                .parse(fuente).getResult().orElseThrow().getType(0);
    }
}
