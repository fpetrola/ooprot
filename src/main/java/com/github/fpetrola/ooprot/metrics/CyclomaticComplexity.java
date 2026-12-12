package com.github.fpetrola.ooprot.metrics;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.WhileStmt;

/**
 * Complejidad ciclomática de McCabe de un cuerpo (D-036): 1 + puntos de decisión. Cuenta 1 por
 * {@code if}, {@code for}, for-each, {@code while}, {@code do}, {@code catch}, ternario, {@code &&},
 * {@code ||}, por cada etiqueta de {@code case} (no {@code default}) y por cada guarda {@code when},
 * y 1 por cada lambda (un camino de ejecución aparte). Las clases locales y anónimas no cuentan.
 */
final class CyclomaticComplexity {

    private final Node body;

    CyclomaticComplexity(Node body) {
        this.body = body;
    }

    int value() {
        return 1 + new OperationBody(body).nodes().stream().mapToInt(CyclomaticComplexity::decisionsIn).sum();
    }

    private static int decisionsIn(Node node) {
        if (node instanceof IfStmt || node instanceof ForStmt || node instanceof ForEachStmt || node instanceof WhileStmt
                || node instanceof DoStmt || node instanceof CatchClause || node instanceof ConditionalExpr
                || node instanceof LambdaExpr) {
            return 1;
        }
        if (node instanceof BinaryExpr binary) {
            return binary.getOperator() == BinaryExpr.Operator.AND || binary.getOperator() == BinaryExpr.Operator.OR ? 1 : 0;
        }
        if (node instanceof SwitchEntry entry) {
            return entry.getLabels().size() + (entry.getGuard().isPresent() ? 1 : 0);
        }
        return 0;
    }
}
