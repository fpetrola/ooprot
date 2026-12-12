package com.github.fpetrola.ooprot.metrics;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Lo que acumula la medición de una clase: la suma de complejidades (WMC) y los datos ajenos distintos (ATFD). */
final class CodeTotals {

    private int weightedMethodCount;
    private final Set<ForeignDataAccess> foreignData = new TreeSet<>();

    /** Suma un método listado en {@code methods[]} y devuelve sus métricas. */
    MethodMetrics addMethod(MemberName member, int cyclomaticComplexity, DataAccesses accesses) {
        addOperation(cyclomaticComplexity, accesses);
        return accesses.metricsOf(member, cyclomaticComplexity);
    }

    /** Suma código que no se lista como método: constructores, inicializadores. */
    void addOperation(int cyclomaticComplexity, DataAccesses accesses) {
        weightedMethodCount += cyclomaticComplexity;
        accesses.addForeignDataTo(foreignData);
    }

    ClassMetrics metricsWith(Ratio tcc, Ratio woc, List<MethodMetrics> methods) {
        return new ClassMetrics(tcc, woc, weightedMethodCount, foreignData.size(), methods);
    }
}
