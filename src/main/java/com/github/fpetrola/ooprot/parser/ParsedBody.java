package com.github.fpetrola.ooprot.parser;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.comments.Comment;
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

    /**
     * Si es el mismo cuerpo que otro, impresos los dos en forma canónica y sin comentarios (D-004): espacios, saltos y
     * comentarios no cuentan ({@code redefineMessage}, {@code SAME_BODY}).
     */
    public boolean sameAs(BlockStmt other) {
        return canonical(block).equals(canonical(other));
    }

    /** El cuerpo impreso en forma canónica, sin comentarios. */
    public static String canonical(BlockStmt body) {
        BlockStmt copy = body.clone();
        copy.getAllContainedComments().forEach(Comment::remove);
        copy.removeComment();
        return copy.toString();
    }
}
