package com.github.fpetrola.ooprot.metrics;

import java.util.Optional;

import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;

/**
 * El receptor de una referencia a método que JavaParser lee como tipo pero es una variable
 * ({@code libro::equals}): un nombre ambiguo que, como dice el lenguaje (JLS 6.5.2), es una variable si
 * hay una con ese nombre a la vista. Para resolverlo se consulta un nombre de expresión en el mismo
 * lugar, que se quita enseguida: el AST queda como estaba.
 */
public final class AmbiguousName {

    private final TypeExpr scope;

    public AmbiguousName(TypeExpr scope) {
        this.scope = scope;
    }

    /** La variable a la que se refiere el nombre, si hay una a la vista; si no, es un tipo. */
    public Optional<ResolvedValueDeclaration> variable() {
        if (!(scope.getType() instanceof ClassOrInterfaceType type) || type.getScope().isPresent()
                || type.getTypeArguments().isPresent() || scope.getParentNode().isEmpty()) {
            return Optional.empty();
        }
        NameExpr name = new NameExpr(type.getNameAsString());
        name.setParentNode(scope.getParentNode().get());
        try {
            return Optional.of(name.resolve());
        } catch (RuntimeException e) {
            return Optional.empty();
        } finally {
            name.setParentNode(null);
        }
    }
}
