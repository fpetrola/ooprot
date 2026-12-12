package com.github.fpetrola.ooprot.pipeline;

/** Escritura: atómica (todos los archivos o ninguno), con la entrada de bitácora como parte del commit. */
final class CommitStage implements Stage {

    @Override
    public String name() {
        return "commit";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.commit();
    }
}
