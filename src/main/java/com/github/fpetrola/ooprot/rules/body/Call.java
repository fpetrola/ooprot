package com.github.fpetrola.ooprot.rules.body;

import java.util.List;

import com.github.fpetrola.ooprot.metrics.Invocation;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;

/**
 * La forma de una llamada: si su receptor escrito es un tipo ({@code Math.max}, {@code java.util.List.of})
 * y no un objeto. Un nombre que resuelve como valor es un objeto; si no, la llamada tiene que resolver a
 * un método estático (el receptor es un tipo). Si no resuelve de ninguna forma, lanza la excepción del
 * solver: quien pregunta falla cerrado (D-042).
 */
final class Call {

    private final MethodCallExpr call;

    Call(MethodCallExpr call) {
        this.call = call;
    }

    /** Si el receptor escrito es un tipo: la llamada es estática y no es un envío de mensaje a un objeto. */
    boolean hasTypeAsReceiver() {
        Expression scope = call.getScope().orElse(null);
        if (scope == null || !(scope.isNameExpr() || scope.isFieldAccessExpr()) || namesAValue(scope)) {
            return false;
        }
        List<ResolvedMethodDeclaration> methods = new Invocation(call).candidates();
        if (methods.stream().allMatch(ResolvedMethodDeclaration::isStatic)) {
            return true;
        }
        throw new IllegalStateException("El receptor de " + call + " no resuelve ni como objeto ni como tipo");
    }

    private static boolean namesAValue(Expression scope) {
        try {
            if (scope instanceof NameExpr name) {
                name.resolve();
            } else {
                scope.asFieldAccessExpr().resolve();
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public String toString() {
        return call.toString();
    }
}
