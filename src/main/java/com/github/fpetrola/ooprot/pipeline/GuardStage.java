package com.github.fpetrola.ooprot.pipeline;

/**
 * Guarda: la config protegida no cambió y la bitácora está íntegra. Vacía hasta la Fase 11
 * (opcional), que agrega el sello de la config y el encadenado de la bitácora.
 */
final class GuardStage implements Stage {

    @Override
    public String name() {
        return "guard";
    }

    @Override
    public void advance(OperationContext<?> context) {
        // Sin guardas en esta etapa del proyecto (plan, Fase 11).
    }
}
