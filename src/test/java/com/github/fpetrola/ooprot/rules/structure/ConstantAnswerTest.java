package com.github.fpetrola.ooprot.rules.structure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * Tramo 8a: el plegado de constantes que comparten {@code TYPE_FLAG}, {@code TYPE_LABEL} y {@code TYPE_DISPATCH}. Cada
 * forma que E-112 enumeró y se plegaba en la Fase 9a, más las tres nuevas (la lambda inmediata,
 * {@code List.of().isEmpty()} y la concatenación de literales); y lo que no es una constante.
 */
class ConstantAnswerTest {

    @ParameterizedTest
    @ValueSource(strings = {
        "return true;",
        "return (boolean) true;",
        "return Boolean.valueOf(true);",
        "return Boolean.TRUE;",
        "return this != null;",
        "return equals(this);",
        "return limite.equals(limite);",
        "return new Object() != null;",
        "return limite != null ? true : true;",
        "assert true; return true;",
        "{ return true; }",
        "if (limite.esCero()) { return true; } return true;",
        "boolean si = true; return si;",
        "return siempre();",
        // tramo 8a: las tres formas nuevas
        "java.util.function.BooleanSupplier s = () -> true; return s.getAsBoolean();",
        "return ((java.util.function.BooleanSupplier) () -> true).getAsBoolean();",
        "java.util.function.BooleanSupplier s = () -> { return true; }; return s.getAsBoolean();",
        "return java.util.List.of().isEmpty();",
        "return java.util.Set.of().isEmpty();",
        "return !java.util.List.of(1).isEmpty();"
    })
    void pliegaLasFormasDeUnaConstante(String cuerpo) {
        assertThat(respuesta(cuerpo)).contains("true");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "return \"tar\" + \"jeta\";|\"tarjeta\"",
        "return \"tarjeta\";|\"tarjeta\"",
        "String t = \"tar\"; return t + \"jeta\";|\"tarjeta\"",
        "return 1 + 2;|(1+2)"
    })
    void pliegaLaConcatenacionDeLiteralesAlMismoValor(String cuerpo, String valor) {
        assertThat(respuesta(cuerpo)).contains(valor);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "return limite.esCero();",
        "return limite.cubre(Dinero.CERO);",
        "java.util.function.BooleanSupplier s = () -> limite.esCero(); return s.getAsBoolean();",
        "return java.util.List.of(limite).isEmpty() == limite.esCero();",
        "return null;",
        "return \"tar\" + limite;"
    })
    void loQueMiraAlObjetoNoEsUnaConstante(String cuerpo) {
        assertThat(respuesta(cuerpo)).isEmpty();
    }

    /** Para una etiqueta (E-111, E-118), un parámetro que el cuerpo no usa no impide plegar; uno que usa, sí. */
    @Test
    void conParametrosSoloPliegaSiNoSeUsan() {
        TypeDeclaration<?> tipo = tipo("""
                public String nombre(Dinero importe) { return "tar" + "jeta"; }
                public String rotulo(Dinero importe) { return importe.esCero() ? "a" : "a"; }
                public String otro(Dinero importe) { return importe.toString(); }
                """);
        ConstantAnswer respuestas = new ConstantAnswer(tipo);

        assertThat(respuestas.constantIgnoringParameters(metodo(tipo, "nombre"))).contains("\"tarjeta\"");
        assertThat(respuestas.constantIgnoringParameters(metodo(tipo, "rotulo"))).isEmpty();
        assertThat(respuestas.constantIgnoringParameters(metodo(tipo, "otro"))).isEmpty();
        assertThat(respuestas.answersAConstant(metodo(tipo, "nombre"))).isFalse();
    }

    private static Optional<String> respuesta(String cuerpo) {
        TypeDeclaration<?> tipo = tipo("public Object responder() { " + cuerpo + " }");
        return new ConstantAnswer(tipo).constantOf(metodo(tipo, "responder"));
    }

    private static MethodDeclaration metodo(TypeDeclaration<?> tipo, String nombre) {
        return tipo.getMethodsByName(nombre).getFirst();
    }

    private static TypeDeclaration<?> tipo(String metodos) {
        String fuente = """
                public final class Tarjeta {
                    private final Dinero limite;
                    public Tarjeta(Dinero limite) { this.limite = limite; }
                    private boolean siempre() { return true; }
                    %s
                }
                """.formatted(metodos);
        return new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_25))
                .parse(fuente).getResult().orElseThrow().getType(0);
    }
}
