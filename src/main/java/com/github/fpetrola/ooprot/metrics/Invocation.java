package com.github.fpetrola.ooprot.metrics;

import java.util.List;
import java.util.Optional;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.resolution.MethodUsage;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Los métodos que puede invocar una llamada o una referencia a método. Si el symbol solver la resuelve,
 * es uno; si no (inferencia de lambdas y referencias que el solver no completa, {@code super} en el
 * cuerpo de una constante de enum), son los métodos con ese nombre (y, en una llamada, esa aridad) del
 * tipo del receptor, que sí se puede calcular. Quien los usa decide solo si todos los candidatos
 * coinciden en lo que le importa; si no hay candidatos o no coinciden, falla cerrado.
 */
public final class Invocation {

    private final Expression invocation;

    public Invocation(MethodCallExpr call) {
        this.invocation = call;
    }

    public Invocation(MethodReferenceExpr reference) {
        this.invocation = reference;
    }

    /** Los candidatos (al menos uno); lanza {@link RuntimeException} si no se pueden determinar. */
    public List<ResolvedMethodDeclaration> candidates() {
        try {
            return List.of(resolvedBySolver());
        } catch (RuntimeException e) {
            List<ResolvedMethodDeclaration> byName = usagesByName(e).stream().map(MethodUsage::getDeclaration).distinct()
                    .toList();
            if (byName.isEmpty()) {
                throw e;
            }
            return byName;
        }
    }

    /** El tipo de retorno, con los parámetros de tipo del receptor sustituidos, si todos los candidatos coinciden. */
    Optional<ResolvedType> returnType() {
        if (!(invocation instanceof MethodCallExpr call)) {
            return Optional.empty();
        }
        try {
            ResolvedMethodDeclaration method = call.resolve();
            return Optional.of(receiverType(call).filter(ResolvedType::isReferenceType)
                    .map(receiver -> receiver.asReferenceType().useThisTypeParametersOnTheGivenType(method.getReturnType()))
                    .orElse(method.getReturnType()));
        } catch (RuntimeException e) {
            List<ResolvedType> returned = usagesByName(e).stream().map(MethodUsage::returnType).distinct().toList();
            return returned.size() == 1 ? Optional.of(returned.getFirst()) : Optional.empty();
        }
    }

    private ResolvedMethodDeclaration resolvedBySolver() {
        return invocation instanceof MethodCallExpr call ? call.resolve() : ((MethodReferenceExpr) invocation).resolve();
    }

    /** Los métodos del tipo del receptor con el nombre (y la aridad, en una llamada), vistos desde ese receptor. */
    private List<MethodUsage> usagesByName(RuntimeException cause) {
        ResolvedType receiver = boundOf(receiverType().orElseThrow(() -> cause));
        if (!receiver.isReferenceType()) {
            throw cause;
        }
        ResolvedReferenceType type = receiver.asReferenceType();
        return type.getTypeDeclaration().orElseThrow(() -> cause).getAllMethods().stream()
                .filter(usage -> usage.getName().equals(name()))
                .filter(this::acceptsArity)
                .map(usage -> usage.replaceReturnType(type.useThisTypeParametersOnTheGivenType(usage.returnType())))
                .toList();
    }

    /**
     * El tipo al que se le habla: la restricción o el comodín que el solver infiere para el parámetro de una
     * lambda ({@code ? super Edicion} en un {@code sorted} tras un {@code map(Map.Entry::getKey)}) se
     * reemplaza por su cota (arrastre de la Fase 3).
     */
    private ResolvedType boundOf(ResolvedType type) {
        if (type.isConstraint()) {
            return type.asConstraintType().getBound();
        }
        return type.isWildcard() && type.asWildcard().isBounded() ? type.asWildcard().getBoundedType() : type;
    }

    private boolean acceptsArity(MethodUsage usage) {
        if (!(invocation instanceof MethodCallExpr call)) {
            return true;
        }
        int arity = call.getArguments().size();
        int declared = usage.getNoParams();
        return declared == arity || usage.getDeclaration().hasVariadicParameter() && arity >= declared - 1;
    }

    private String name() {
        return invocation instanceof MethodCallExpr call ? call.getNameAsString()
                : ((MethodReferenceExpr) invocation).getIdentifier();
    }

    private Optional<ResolvedType> receiverType() {
        if (invocation instanceof MethodCallExpr call) {
            return receiverType(call);
        }
        Expression scope = ((MethodReferenceExpr) invocation).getScope();
        if (scope instanceof TypeExpr typeExpr) {
            return Optional.of(new AmbiguousName(typeExpr).variable().map(ResolvedValueDeclaration::getType)
                    .orElseGet(() -> typeExpr.getType().resolve()));
        }
        return Optional.of(new StaticType(scope).resolve());
    }

    private static Optional<ResolvedType> receiverType(MethodCallExpr call) {
        Optional<Expression> scope = call.getScope();
        if (scope.isEmpty() || scope.get() instanceof SuperExpr || scope.get() instanceof ThisExpr) {
            return StaticType.enclosingTypeOf(call);
        }
        try {
            return Optional.of(new StaticType(scope.get()).resolve());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    @Override
    public String toString() {
        return invocation.toString();
    }
}
