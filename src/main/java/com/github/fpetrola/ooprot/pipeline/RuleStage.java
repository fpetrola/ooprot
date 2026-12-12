package com.github.fpetrola.ooprot.pipeline;

import com.github.fpetrola.ooprot.metrics.MetricsCalculator;

/**
 * Reglas y métricas sobre la foto resultante. Calcula las métricas de las clases tocadas antes y
 * después de la transformación (para {@code applied}). Una clase que no se puede medir antes no
 * rechaza; una que no se puede medir después se decide tras compilar (D-042). Las reglas llegan con
 * la Fase 3.
 */
final class RuleStage implements Stage {

    private final MetricsCalculator calculator = new MetricsCalculator();

    @Override
    public String name() {
        return "rules";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.measureWith(calculator);
    }
}
