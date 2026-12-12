package com.github.fpetrola.ooprot.pipeline;

/** Una etapa del pipeline de escritura: hace avanzar el contexto de la operación o la rechaza. */
interface Stage {

    /** El nombre con que aparece en {@code timings}. */
    String name();

    /** Avanza la operación; para rechazarla lanza {@link com.github.fpetrola.ooprot.outcome.RejectedException}. */
    void advance(OperationContext<?> context);
}
