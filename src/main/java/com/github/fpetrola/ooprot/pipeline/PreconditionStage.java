package com.github.fpetrola.ooprot.pipeline;

/** Precondición: toma la foto actual del dominio y verifica las precondiciones propias de la operación. */
final class PreconditionStage implements Stage {

    @Override
    public String name() {
        return "precondition";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.verifyPreconditions();
    }
}
