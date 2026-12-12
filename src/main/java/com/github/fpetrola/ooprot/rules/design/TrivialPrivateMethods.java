package com.github.fpetrola.ooprot.rules.design;

import java.util.List;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;

/**
 * Los métodos privados triviales de un tipo (E-013): de una sola sentencia y usados desde un solo lugar
 * del tipo (una llamada sin receptor o con {@code this}, o una referencia {@code this::m}). Un privado
 * reusado desde varios lugares nombra algo y no fragmenta.
 */
final class TrivialPrivateMethods {

    private final TypeDeclaration<?> type;

    TrivialPrivateMethods(TypeDeclaration<?> type) {
        this.type = type;
    }

    List<String> selectors() {
        return type.getMethods().stream()
                .filter(MethodDeclaration::isPrivate)
                .filter(method -> method.getBody().filter(body -> body.getStatements().size() == 1).isPresent())
                .filter(method -> usesOf(method) == 1)
                .map(method -> method.getNameAsString())
                .toList();
    }

    private long usesOf(MethodDeclaration method) {
        String name = method.getNameAsString();
        int arity = method.getParameters().size();
        long calls = type.findAll(MethodCallExpr.class, call -> call.getNameAsString().equals(name)
                && call.getArguments().size() == arity
                && call.getScope().map(scope -> scope.isThisExpr()).orElse(true)).size();
        long references = type.findAll(MethodReferenceExpr.class, reference -> reference.getIdentifier().equals(name)
                && reference.getScope().isThisExpr()).size();
        return calls + references;
    }
}
