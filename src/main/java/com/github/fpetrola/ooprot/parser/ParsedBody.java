package com.github.fpetrola.ooprot.parser;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.BlockStmt;

/** Las sentencias de un cuerpo de método que mandó el agente, ya verificadas como un único bloque. */
public final class ParsedBody {

    private final BlockStmt block;

    ParsedBody(BlockStmt block) {
        this.block = block;
    }

    /** Reemplaza el cuerpo del método por una copia de este bloque. */
    public void installAsBodyOf(MethodDeclaration method) {
        method.setBody(block.clone());
    }
}
