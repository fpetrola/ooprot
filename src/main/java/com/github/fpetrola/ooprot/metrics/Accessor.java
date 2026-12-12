package com.github.fpetrola.ooprot.metrics;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * Decide por la forma, no por el nombre, si un método es un accesor de un atributo de su clase
 * (D-036). Getter: de instancia, sin parámetros, no {@code void}, y su cuerpo es solo
 * {@code return f;} o {@code return this.f;}. Setter: de instancia, {@code void}, un parámetro, y su
 * cuerpo es solo {@code f = p;} o {@code this.f = p;}. {@code f} es un campo de instancia (o un
 * componente de record) de la clase que declara el método. {@code darTotal()} que devuelve un campo
 * es un getter aunque no se llame {@code get...}.
 */
public final class Accessor {

    private final MethodDeclaration method;

    public Accessor(MethodDeclaration method) {
        this.method = method;
    }

    /** El atributo al que accede, o vacío si el método no es un accesor. */
    Optional<String> attribute() {
        if (method.isStatic() || method.getBody().isEmpty() || method.getBody().get().getStatements().size() != 1) {
            return Optional.empty();
        }
        Set<String> fields = instanceFieldsOfDeclaringType();
        Statement only = method.getBody().get().getStatements().getFirst().orElseThrow();
        Optional<String> attribute = method.getParameters().isEmpty() && !method.getType().isVoidType()
                ? returned(only) : assigned(only);
        return attribute.filter(fields::contains);
    }

    public boolean isAccessor() {
        return attribute().isPresent();
    }

    private Optional<String> returned(Statement statement) {
        return statement.toReturnStmt().flatMap(ReturnStmt::getExpression).flatMap(Accessor::fieldNamed);
    }

    private Optional<String> assigned(Statement statement) {
        if (method.getParameters().size() != 1 || !method.getType().isVoidType()) {
            return Optional.empty();
        }
        String parameter = method.getParameter(0).getNameAsString();
        return statement.toExpressionStmt().map(ExpressionStmt::getExpression).flatMap(Expression::toAssignExpr)
                .filter(assignment -> assignment.getOperator() == AssignExpr.Operator.ASSIGN)
                .filter(assignment -> assignment.getValue().isNameExpr()
                        && assignment.getValue().asNameExpr().getNameAsString().equals(parameter))
                .flatMap(assignment -> fieldNamed(assignment.getTarget()))
                .filter(field -> !field.equals(parameter) || assignedThroughThis(statement));
    }

    private static boolean assignedThroughThis(Statement statement) {
        return statement.asExpressionStmt().getExpression().asAssignExpr().getTarget().isFieldAccessExpr();
    }

    /** {@code f} o {@code this.f}. */
    private static Optional<String> fieldNamed(Expression expression) {
        if (expression.isNameExpr()) {
            return Optional.of(expression.asNameExpr().getNameAsString());
        }
        return expression.toFieldAccessExpr().filter(access -> access.getScope().isThisExpr())
                .map(access -> access.getNameAsString());
    }

    private Set<String> instanceFieldsOfDeclaringType() {
        Set<String> fields = new HashSet<>();
        method.findAncestor(TypeDeclaration.class).ifPresent(type -> {
            ((TypeDeclaration<?>) type).getFields().stream().filter(field -> !field.isStatic())
                    .forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getNameAsString())));
            if (type instanceof RecordDeclaration record) {
                record.getParameters().forEach(component -> fields.add(component.getNameAsString()));
            }
        });
        return fields;
    }
}
