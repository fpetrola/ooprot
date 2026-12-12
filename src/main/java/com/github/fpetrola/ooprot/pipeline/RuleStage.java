package com.github.fpetrola.ooprot.pipeline;

import com.github.fpetrola.ooprot.metrics.MetricsCalculator;
import com.github.fpetrola.ooprot.rules.RuleSet;

/**
 * Reglas y métricas sobre la foto resultante. Calcula las métricas de las clases tocadas antes y
 * después de la transformación (para {@code applied}) y evalúa las reglas del perfil sobre las clases
 * afectadas y el dominio. Una clase que no se puede medir antes no rechaza; un símbolo que no resuelve
 * después (al medir o en una regla) se decide tras compilar (D-042).
 */
final class RuleStage implements Stage {

    private final MetricsCalculator calculator = new MetricsCalculator();
    private final RuleSet rules;

    RuleStage(RuleSet rules) {
        this.rules = rules;
    }

    @Override
    public String name() {
        return "rules";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.measureWith(calculator);
        context.checkWith(rules);
    }
}
