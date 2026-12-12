package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;

/**
 * Los métodos de la clase que alcanza un método siguiendo sus llamadas a métodos propios,
 * transitivamente (él incluido). TCC lo usa para los atributos compartidos (D-036) y la envidia para
 * los datos que usa un método a través de sus ayudantes (E-040, D-062).
 */
final class OwnCallClosure {

    private final Map<MethodDeclaration, DataAccesses> accessesByMethod;

    OwnCallClosure(Map<MethodDeclaration, DataAccesses> accessesByMethod) {
        this.accessesByMethod = accessesByMethod;
    }

    List<DataAccesses> reachedFrom(MethodDeclaration start) {
        List<DataAccesses> reached = new ArrayList<>();
        Set<MethodDeclaration> visited = new HashSet<>();
        Deque<MethodDeclaration> pending = new ArrayDeque<>(List.of(start));
        while (!pending.isEmpty()) {
            MethodDeclaration method = pending.pop();
            DataAccesses accesses = accessesByMethod.get(method);
            if (visited.add(method) && accesses != null) {
                reached.add(accesses);
                accesses.addOwnCallsTo(pending);
            }
        }
        return reached;
    }
}
