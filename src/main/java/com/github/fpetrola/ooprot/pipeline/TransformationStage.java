package com.github.fpetrola.ooprot.pipeline;

/** Transformación: la operación propone sus cambios y se arma la foto resultante, todo en memoria. */
final class TransformationStage implements Stage {

    @Override
    public String name() {
        return "transform";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.transform();
    }
}
