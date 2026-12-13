package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.Optional;

import com.github.javaparser.ast.expr.Expression;

/**
 * El oráculo de casos de la especialización (Fase 9b, 9b.2): para un caso dado (una constante del código de tipo, un
 * implementador de un rol), contesta cuánto vale una expresión que depende del caso. El especializador lo consulta de
 * abajo hacia arriba, con los hijos de la expresión ya sustituidos y plegados: el código propio ({@code etapa} vale
 * {@code 0}), una prueba de caso ({@code estado == EstadoEnvio.RETIRADO}), el objeto de un caso
 * ({@code new EstadoEnvio(1)} es {@code new Retirado()}). Lo que no conoce lo deja como está.
 */
@FunctionalInterface
public interface CaseOracle {

    /** El reemplazo de la expresión en este caso, o vacío si no depende del caso o no se puede evaluar. */
    Optional<Expression> answer(Expression expression);
}
