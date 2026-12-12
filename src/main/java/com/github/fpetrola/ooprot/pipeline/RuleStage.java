package com.github.fpetrola.ooprot.pipeline;

/**
 * Reglas y métricas sobre la foto resultante. Sin reglas en la Fase 1: el motor y las reglas base
 * llegan con la Fase 3, las métricas con la Fase 2.
 */
final class RuleStage implements Stage {

    @Override
    public String name() {
        return "rules";
    }

    @Override
    public void advance(OperationContext<?> context) {
        // Todavía no hay reglas activas (plan, Fase 3).
    }
}
