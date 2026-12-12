package com.github.fpetrola.ooprot.rules.body;

import java.util.Optional;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;

/**
 * Si una expresión puede valer {@code null} por cómo está escrita (E-057): el literal, entre paréntesis
 * o con cast, una rama de un ternario, {@code orElse(null)}, o una variable local que se inicializa o se
 * asigna con alguna de esas.
 */
final class NullResult {

    private final Expression expression;

    NullResult(Expression expression) {
        this.expression = expression;
    }

    boolean mayBeNull() {
        return mayBeNull(expression, 0);
    }

    private static boolean mayBeNull(Expression expression, int depth) {
        if (depth > 8) {
            return false;
        }
        if (expression instanceof NullLiteralExpr) {
            return true;
        }
        if (expression instanceof EnclosedExpr enclosed) {
            return mayBeNull(enclosed.getInner(), depth + 1);
        }
        if (expression instanceof CastExpr cast) {
            return mayBeNull(cast.getExpression(), depth + 1);
        }
        if (expression instanceof ConditionalExpr conditional) {
            return mayBeNull(conditional.getThenExpr(), depth + 1) || mayBeNull(conditional.getElseExpr(), depth + 1);
        }
        if (expression instanceof MethodCallExpr call) {
            return call.getNameAsString().equals("orElse") && call.getArguments().size() == 1
                    && mayBeNull(call.getArgument(0), depth + 1);
        }
        if (expression instanceof NameExpr name) {
            return localNamed(name).filter(variable -> storesNull(variable, depth)).isPresent();
        }
        return false;
    }

    private static Optional<VariableDeclarator> localNamed(NameExpr name) {
        Optional<Node> scope = name.findAncestor(Node.class,
                candidate -> candidate instanceof LambdaExpr || candidate instanceof BodyDeclaration);
        return scope.flatMap(found -> found.findAll(VariableDeclarator.class).stream()
                .filter(variable -> variable.getNameAsString().equals(name.getNameAsString()))
                .filter(variable -> variable.getParentNode().filter(parent -> !(parent instanceof BodyDeclaration)).isPresent())
                .findFirst());
    }

    private static boolean storesNull(VariableDeclarator variable, int depth) {
        if (variable.getInitializer().filter(initial -> mayBeNull(initial, depth + 1)).isPresent()) {
            return true;
        }
        Optional<Node> scope = variable.findAncestor(Node.class,
                candidate -> candidate instanceof LambdaExpr || candidate instanceof BodyDeclaration);
        return scope.map(found -> found.findAll(AssignExpr.class).stream()
                .anyMatch(assignment -> assignment.getTarget() instanceof NameExpr target
                        && target.getNameAsString().equals(variable.getNameAsString())
                        && mayBeNull(assignment.getValue(), depth + 1)))
                .orElse(false);
    }

    @Override
    public String toString() {
        return expression.toString();
    }
}
