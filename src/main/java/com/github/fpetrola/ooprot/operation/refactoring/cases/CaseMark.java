package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.Optional;

import com.github.javaparser.ast.DataKey;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.Expression;

/**
 * La marca de una expresión que, en el caso que se especializa, es un objeto conocido del código de tipo: una
 * constante ({@code EstadoEnvio.RETIRADO}), el receptor ({@code this} dentro del código), el campo de estado del dueño
 * o un {@code new EstadoEnvio(1)} plegado. Las pruebas entre dos marcas se pliegan; lo que queda marcado al final se
 * materializa como el objeto de su caso ({@code new Retirado()}, o {@code this} si es el propio).
 */
public final class CaseMark {

    private static final DataKey<String> CASE = new DataKey<>() {
    };

    private CaseMark() {
    }

    /** Marca la expresión con el caso (el nombre de la constante) y la devuelve. */
    public static <E extends Expression> E mark(E expression, String caseName) {
        expression.setData(CASE, caseName);
        return expression;
    }

    /** El caso de una expresión marcada. */
    public static Optional<String> of(Node node) {
        return node.containsData(CASE) ? Optional.of(node.getData(CASE)) : Optional.empty();
    }

    public static boolean isMarked(Node node) {
        return node.containsData(CASE);
    }
}
