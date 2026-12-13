package com.github.fpetrola.ooprot.operation.polymorphism;

import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.type.Type;

/**
 * Lo que un rol y sus implementadores no pueden ser, compartido por {@code defineRole}, {@code addImplementor} y los
 * refactorings que generan roles ({@code replaceTypeCodeWithState}, revisión de los pasos 1 a 7 de la 9b, D-111): un
 * mensaje sin parámetros que devuelve un dato suelto ({@code ROLE_ACCESSOR}, D-103) y una implementación que solo lanza
 * {@code UnsupportedOperationException} ({@code REFUSED_MESSAGE}, D-105).
 */
public final class RoleContract {

    private static final Set<String> ANSWERS = Set.of("void", "boolean", "Boolean", "java.lang.Boolean");

    private RoleContract() {
    }

    /**
     * Si el tipo de retorno de un mensaje sin parámetros es un dato suelto: solo pasan {@code void}, {@code boolean}
     * (también envuelto) y un tipo simple sin argumentos de tipo que es el mismo rol o una clase del dominio.
     */
    public static boolean isLooseData(Type type, ClassName role, DomainSnapshot snapshot) {
        if (ANSWERS.contains(type.asString())) {
            return false;
        }
        if (!type.isClassOrInterfaceType()) {
            return true;
        }
        var classType = type.asClassOrInterfaceType();
        if (classType.getScope().isPresent() || classType.getTypeArguments().isPresent()) {
            return true;
        }
        String name = classType.getNameAsString();
        return !name.equals(role.toString()) && !snapshot.contains(new ClassName(name));
    }

    /** Si el cuerpo, sin bloques anidados, es solo {@code throw new UnsupportedOperationException(...)}. */
    public static boolean refuses(MethodDeclaration method) {
        return method.getBody().flatMap(RoleContract::onlyStatement)
                .filter(Statement::isThrowStmt)
                .map(statement -> statement.asThrowStmt().getExpression())
                .filter(Expression::isObjectCreationExpr)
                .map(expression -> expression.asObjectCreationExpr().getType().getNameAsString())
                .filter("UnsupportedOperationException"::equals).isPresent();
    }

    private static Optional<Statement> onlyStatement(BlockStmt block) {
        if (block.getStatements().size() != 1) {
            return Optional.empty();
        }
        Statement statement = block.getStatement(0);
        return statement.isBlockStmt() ? onlyStatement(statement.asBlockStmt()) : Optional.of(statement);
    }
}
