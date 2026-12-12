package com.github.fpetrola.ooprot.rules.structure;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.metrics.Accessor;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;

/**
 * Clasifica una operación de un value object por su forma: si no es una operación real (accesor,
 * protocolo de igualdad, comparación con otro objeto o conversión de un campo a texto), dice cuál de
 * esas es. Solo cuentan los métodos de instancia; las fábricas estáticas no son operaciones.
 */
final class TrivialOperation {

    private static final Set<String> EQUALITY_PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0", "compareTo/1");
    private static final Set<String> COMPARING_CALLS = Set.of("equals", "equalsIgnoreCase", "compareTo", "compare",
            "hashCode");
    private static final Set<BinaryExpr.Operator> COMPARING_OPERATORS = Set.of(BinaryExpr.Operator.EQUALS,
            BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
            BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS, BinaryExpr.Operator.AND,
            BinaryExpr.Operator.OR);
    private static final Set<String> CONVERTING_CALLS = Set.of("toString", "valueOf", "name");

    private final TypeDeclaration<?> owner;
    private final MethodDeclaration method;

    TrivialOperation(TypeDeclaration<?> owner, MethodDeclaration method) {
        this.owner = owner;
        this.method = method;
    }

    /** Qué clase de operación trivial es, o vacío si es una operación real. */
    Optional<String> kind() {
        String signature = method.getNameAsString() + "/" + method.getParameters().size();
        if (EQUALITY_PROTOCOL.contains(signature)) {
            return Optional.of("igualdad");
        }
        if (new Accessor(method).isAccessor()) {
            return Optional.of("accesor");
        }
        Optional<Expression> returned = onlyReturnedExpression();
        if (returned.isPresent() && comparesWithAnother() && isComparison(returned.get())) {
            return Optional.of("comparación");
        }
        if (returned.isPresent() && method.getParameters().isEmpty() && isConversion(returned.get())) {
            return Optional.of("conversión");
        }
        return Optional.empty();
    }

    /** Si es una operación del objeto (de instancia); las fábricas estáticas no cuentan. */
    boolean isOperation() {
        return !method.isStatic();
    }

    String signature() {
        return method.getNameAsString() + "/" + method.getParameters().size();
    }

    private Optional<Expression> onlyReturnedExpression() {
        return method.getBody().filter(body -> body.getStatements().size() == 1)
                .flatMap(body -> body.getStatement(0).toReturnStmt())
                .flatMap(ReturnStmt::getExpression);
    }

    /** Un parámetro del propio tipo (o {@code Object}): la operación compara este objeto con otro. */
    private boolean comparesWithAnother() {
        return method.getParameters().size() == 1 && List.of(owner.getNameAsString(), "Object", "java.lang.Object")
                .contains(method.getParameter(0).getType().asString());
    }

    /** Solo comparaciones, conectores lógicos, nombres, campos y literales: no calcula nada. */
    private static boolean isComparison(Expression expression) {
        return expression.findAll(Node.class).stream().allMatch(node -> !(node instanceof Expression part)
                || part instanceof NameExpr || part instanceof FieldAccessExpr || part instanceof ThisExpr
                || part instanceof LiteralExpr || part instanceof EnclosedExpr
                || part instanceof UnaryExpr unary && unary.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT
                || part instanceof BinaryExpr binary && COMPARING_OPERATORS.contains(binary.getOperator())
                || part instanceof MethodCallExpr call && COMPARING_CALLS.contains(call.getNameAsString()));
    }

    /** Un campo pasado a texto: {@code f.toString()}, {@code String.valueOf(f)}, {@code "$" + f}, {@code f.name()}. */
    private static boolean isConversion(Expression expression) {
        boolean onlyConverts = expression.findAll(Node.class).stream().allMatch(node -> !(node instanceof Expression part)
                || part instanceof NameExpr || part instanceof FieldAccessExpr || part instanceof ThisExpr
                || part instanceof LiteralExpr || part instanceof EnclosedExpr
                || part instanceof BinaryExpr binary && binary.getOperator() == BinaryExpr.Operator.PLUS
                || part instanceof MethodCallExpr call && CONVERTING_CALLS.contains(call.getNameAsString()));
        return onlyConverts && !(expression instanceof NameExpr) && !(expression instanceof LiteralExpr);
    }

    @Override
    public String toString() {
        return signature();
    }
}
