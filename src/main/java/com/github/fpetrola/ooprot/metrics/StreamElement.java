package com.github.fpetrola.ooprot.metrics;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.resolution.MethodUsage;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * El tipo de los elementos de un {@code Stream} cuando el solver lo deja como variable de tipo: después de
 * un {@code map(Map.Entry::getKey)} infiere {@code Stream<K>} y el parámetro de la lambda siguiente
 * ({@code sorted((uno, otro) -> uno.ordenRespectoDe(otro))}) queda sin tipo (arrastre de la Fase 3, D-067).
 * Sigue la cadena hacia atrás: las operaciones que conservan los elementos y los {@code map} con una
 * referencia a un método sin parámetros del elemento. Si no llega a un tipo concreto, no responde.
 */
final class StreamElement {

    private static final String STREAM = "java.util.stream.Stream";
    /** Operaciones cuyo resultado tiene los mismos elementos que el receptor. */
    private static final Set<String> PRESERVING = Set.of("sorted", "filter", "distinct", "peek", "limit", "skip",
            "takeWhile", "dropWhile", "parallel", "sequential", "unordered", "onClose");
    /** Operaciones cuya lambda recibe elementos del receptor. */
    private static final Set<String> OVER_ELEMENTS = Set.of("sorted", "filter", "peek", "takeWhile", "dropWhile", "map",
            "flatMap", "mapToInt", "mapToLong", "mapToDouble", "mapToObj", "forEach", "forEachOrdered", "anyMatch",
            "allMatch", "noneMatch", "max", "min");

    private final NameExpr name;

    StreamElement(NameExpr name) {
        this.name = name;
    }

    /** El tipo del parámetro de lambda que nombra la expresión, si es un elemento de un stream que se puede seguir. */
    Optional<ResolvedType> type() {
        Optional<Parameter> parameter = lambdaParameter();
        if (parameter.isEmpty()) {
            return Optional.empty();
        }
        return parameter.get().getParentNode().flatMap(lambda -> lambda.getParentNode())
                .filter(MethodCallExpr.class::isInstance).map(MethodCallExpr.class::cast)
                .filter(call -> OVER_ELEMENTS.contains(call.getNameAsString()))
                .flatMap(MethodCallExpr::getScope)
                .flatMap(this::elementOf);
    }

    private Optional<Parameter> lambdaParameter() {
        Optional<LambdaExpr> lambda = name.findAncestor(LambdaExpr.class);
        while (lambda.isPresent()) {
            Optional<Parameter> declared = lambda.get().getParameters().stream()
                    .filter(parameter -> parameter.getNameAsString().equals(name.getNameAsString())).findFirst();
            if (declared.isPresent()) {
                return declared;
            }
            lambda = lambda.get().findAncestor(LambdaExpr.class);
        }
        return Optional.empty();
    }

    private Optional<ResolvedType> elementOf(Expression stream) {
        Optional<ResolvedType> declared = declaredElementOf(stream);
        if (declared.isPresent() || !(stream instanceof MethodCallExpr call) || call.getScope().isEmpty()) {
            return declared;
        }
        if (PRESERVING.contains(call.getNameAsString())) {
            return elementOf(call.getScope().get());
        }
        if (call.getNameAsString().equals("map") && call.getArguments().size() == 1
                && call.getArgument(0) instanceof MethodReferenceExpr reference) {
            return elementOf(call.getScope().get()).flatMap(element -> resultOf(element, reference.getIdentifier()));
        }
        return Optional.empty();
    }

    private Optional<ResolvedType> declaredElementOf(Expression stream) {
        try {
            ResolvedType type = stream.calculateResolvedType();
            if (!type.isReferenceType() || !type.asReferenceType().getQualifiedName().equals(STREAM)) {
                return Optional.empty();
            }
            List<ResolvedType> parameters = type.asReferenceType().typeParametersValues();
            return parameters.size() == 1 && parameters.getFirst().isReferenceType()
                    ? Optional.of(parameters.getFirst()) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Lo que devuelve el método sin parámetros del elemento, con los parámetros de tipo del elemento sustituidos. */
    private Optional<ResolvedType> resultOf(ResolvedType element, String selector) {
        if (!element.isReferenceType()) {
            return Optional.empty();
        }
        ResolvedReferenceType type = element.asReferenceType();
        List<ResolvedType> returned = type.getTypeDeclaration().map(declaration -> declaration.getAllMethods().stream()
                        .filter(usage -> usage.getName().equals(selector) && usage.getNoParams() == 0)
                        .map(MethodUsage::returnType).map(type::useThisTypeParametersOnTheGivenType).distinct().toList())
                .orElse(List.of());
        return returned.size() == 1 && returned.getFirst().isReferenceType() ? Optional.of(returned.getFirst())
                : Optional.empty();
    }
}
