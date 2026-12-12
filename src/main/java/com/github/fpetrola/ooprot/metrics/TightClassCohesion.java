package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * TCC (D-036): pares de métodos visibles (no privados, no estáticos, con cuerpo) que comparten al
 * menos un atributo declarado en la clase, sobre el total de pares. Un método usa los atributos que
 * toca directamente y los de los métodos propios que invoca, transitivamente.
 */
final class TightClassCohesion {

    private final TypeDeclaration<?> type;
    private final Map<MethodDeclaration, DataAccesses> accessesByMethod;

    TightClassCohesion(TypeDeclaration<?> type, Map<MethodDeclaration, DataAccesses> accessesByMethod) {
        this.type = type;
        this.accessesByMethod = accessesByMethod;
    }

    Ratio ratio() {
        List<Set<String>> visible = type.getMethods().stream()
                .filter(method -> !method.isPrivate() && !method.isStatic() && method.getBody().isPresent())
                .map(this::attributesReachedFrom)
                .toList();
        int pairs = visible.size() * (visible.size() - 1) / 2;
        int connected = 0;
        for (int i = 0; i < visible.size(); i++) {
            for (int j = i + 1; j < visible.size(); j++) {
                Set<String> shared = new HashSet<>(visible.get(i));
                shared.retainAll(visible.get(j));
                connected += shared.isEmpty() ? 0 : 1;
            }
        }
        return Ratio.of(connected, pairs);
    }

    private Set<String> attributesReachedFrom(MethodDeclaration start) {
        Set<String> attributes = new HashSet<>();
        Set<MethodDeclaration> visited = new HashSet<>();
        Deque<MethodDeclaration> pending = new ArrayDeque<>(List.of(start));
        while (!pending.isEmpty()) {
            MethodDeclaration method = pending.pop();
            DataAccesses accesses = accessesByMethod.get(method);
            if (visited.add(method) && accesses != null) {
                accesses.addDeclaredAttributesTo(attributes);
                accesses.addOwnCallsTo(pending);
            }
        }
        return attributes;
    }
}
