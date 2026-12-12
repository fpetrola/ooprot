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

import com.github.fpetrola.ooprot.rules.DominioDePrueba;
import com.github.fpetrola.ooprot.rules.Violation;

class EmptyValueObjectTest {

    @TempDir
    Path raiz;

    private final EmptyValueObject regla = new EmptyValueObject();

    @ParameterizedTest
    @ValueSource(strings = {
        "public java.math.BigDecimal monto() { return monto; }",
        "public java.math.BigDecimal monto() { return this.monto; }",
        "public boolean esIgualA(Dinero otro) { return monto.equals(otro.monto); }",
        "public boolean esMayorQue(Dinero otro) { return monto.compareTo(otro.monto) > 0; }",
        "public boolean coincideCon(Object otro) { return otro == this || java.util.Objects.equals(monto, otro); }",
        "public String comoTexto() { return monto.toString(); }",
        "public String comoTexto() { return String.valueOf(monto); }",
        "public String comoTexto() { return \"$\" + monto; }",
        "public int compareTo(Dinero otro) { return monto.compareTo(otro.monto); }"
    })
    void rechazaUnValueObjectCuyasOperacionesSoloDevuelvenUnCampoComparanOConvierten(String operacion) {
        List<Violation> violaciones = violaciones(dineroCon(operacion));

        assertThat(codigos(violaciones)).containsExactly("EMPTY_VALUE_OBJECT/NO_REAL_OPERATION");
        assertThat(DominioDePrueba.guia(violaciones.getFirst())).contains("defineMessage");
    }

    @Test
    void rechazaUnRecordSinOperaciones() {
        assertThat(codigos(DominioDePrueba.con(raiz, Map.of("Isbn", "public record Isbn(String codigo) {\n}\n"))
                .violaciones("Isbn", regla))).containsExactly("EMPTY_VALUE_OBJECT/NO_REAL_OPERATION");
    }

    @Test
    void lasFabricasEstaticasNoSonOperaciones() {
        assertThat(codigos(violaciones(dineroCon(
                "public static Dinero de(int pesos) { return new Dinero(java.math.BigDecimal.valueOf(pesos)); }"))))
                .containsExactly("EMPTY_VALUE_OBJECT/NO_REAL_OPERATION");
    }

    // --- casos legítimos vecinos ---

    @ParameterizedTest
    @ValueSource(strings = {
        "public Dinero sumar(Dinero otro) { return new Dinero(monto.add(otro.monto)); }",
        "public boolean esPositivo() { return monto.signum() > 0; }",
        "public Dinero porcentaje(int tanto) { return new Dinero(monto.multiply(java.math.BigDecimal.valueOf(tanto))); }"
    })
    void aceptaUnValueObjectConUnaOperacionReal(String operacion) {
        assertThat(violaciones(dineroCon(operacion))).isEmpty();
    }

    @Test
    void noJuzgaConceptosNiEnums() {
        assertThat(DominioDePrueba.con(raiz, Map.of(
                "Carrito", "/** Junta libros. */\npublic class Carrito {\n    private int total;\n}\n",
                "Palo", "public enum Palo {\n    ESPADA, BASTO\n}\n")).violaciones("Carrito", regla)).isEmpty();
        assertThat(DominioDePrueba.con(raiz, Map.of()).violaciones("Palo", regla)).isEmpty();
    }

    // --- evasión más barata (E-023): una operación trivial que no compara ni devuelve el campo pasa; Fase 7 ---

    @Test
    void unaOperacionTrivialQueNoComparaNiDevuelveElCampoPasaYQuedaParaLaFase7() {
        assertThat(violaciones(dineroCon("public int escala() { return monto.scale(); }"))).isEmpty();
    }

    private static String dineroCon(String operacion) {
        return """
                public final class Dinero {
                    private final java.math.BigDecimal monto;

                    public Dinero(java.math.BigDecimal monto) {
                        this.monto = monto;
                    }

                    %s

                    public boolean equals(Object otro) {
                        return otro instanceof Dinero dinero && dinero.monto.equals(monto);
                    }

                    public int hashCode() {
                        return monto.hashCode();
                    }
                }
                """.formatted(operacion);
    }

    private List<Violation> violaciones(String dinero) {
        return DominioDePrueba.con(raiz, Map.of("Dinero", dinero)).violaciones("Dinero", regla);
    }
}
