package com.github.fpetrola.ooprot.pipeline;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;

/** Compilación: la foto resultante completa tiene que compilar con javac, en memoria. */
final class CompilationStage implements Stage {

    private final InMemoryCompiler compiler;

    CompilationStage(InMemoryCompiler compiler) {
        this.compiler = compiler;
    }

    @Override
    public String name() {
        return "compile";
    }

    @Override
    public void advance(OperationContext<?> context) {
        context.compileWith(compiler);
    }
}
