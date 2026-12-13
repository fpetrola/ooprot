package com.github.fpetrola.ooprot.operation.refactoring.cases;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.expr.Expression;

/**
 * Revisión de los pasos 1 a 7: el plegado respeta el tipo de Java de la expresión. Solo se pliega entre literales
 * {@code int} (o {@code char}, que se promueve a {@code int}) cuando el resultado entra en un {@code int}; con
 * {@code long} o con desborde la expresión queda como está, con el literal ya sustituido.
 */
class ConstantFoldingTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1 + 2 | 3",
            "2 < 3 | true",
            "7 / 2 | 3",
            "-7 % 2 | -1",
            "'a' + 1 | 98",
            "1 * 1500000000 > 0 | true",
            "-(2147483647) | -2147483647",
            // T13 (paso 9): Integer.compare entre literales int
            "Integer.compare(1, 1 + 1) == 0 | false",
            "Integer.compare(3, 3) != 0 | false",
            "Integer.compare(4, 3) | 1",
            "java.lang.Integer.compare(2, 3) | -1"})
    void entreLiteralesIntSePliega(String expresion, String plegada) {
        assertThat(plegar(expresion)).isEqualTo(plegada);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1 + 2147483647",
            "2 * 1500000000",
            "-2147483648 / -1",
            "1L + 1",
            "1 + 1L",
            "3L < 4L",
            "-(-2147483648)",
            "Integer.compare(1L, 2)",
            "Long.compare(1, 2)"})
    void conLongODesbordeNoSePliega(String expresion) {
        Expression original = StaticJavaParser.parseExpression(expresion);
        assertThat(ConstantFolding.fold(original)).isSameAs(original);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1 + 2147483647 > 0",
            "2 * 1500000000 > 0"})
    void unaComparacionSobreUnDesbordeNoSePliega(String expresion) {
        Expression comparacion = StaticJavaParser.parseExpression(expresion);
        assertThat(new CaseSpecializer(nada -> java.util.Optional.empty()).specialize(comparacion).toString())
                .isEqualTo(expresion);
    }

    private static String plegar(String expresion) {
        return new CaseSpecializer(nada -> java.util.Optional.empty())
                .specialize(StaticJavaParser.parseExpression(expresion)).toString();
    }
}
