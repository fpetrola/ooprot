package com.github.fpetrola.ooprot.parser;

import com.github.javaparser.ast.expr.Expression;

/** Una expresión Java que mandó el agente, verificada como una única expresión y nada más. */
public final class ParsedExpression {

    private final Expression expression;

    ParsedExpression(Expression expression) {
        this.expression = expression;
    }

    /** Una copia de la expresión, para ponerla en un nodo nuevo (un argumento, un inicializador, una condición). */
    public Expression copy() {
        return expression.clone();
    }

    @Override
    public String toString() {
        return expression.toString();
    }
}
