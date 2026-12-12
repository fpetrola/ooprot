package com.github.fpetrola.ooprot.pipeline;

/** Parseo: valida la forma de los argumentos y parsea cada fragmento de Java (sin inyección de código). */
final class ParameterParsingStage implements Stage {

    @Override
    public String name() {
        return "parse";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.parseArguments();
    }
}
