package com.github.fpetrola.ooprot.parser;

import com.github.javaparser.ast.nodeTypes.NodeWithJavadoc;

/**
 * La responsabilidad que declaró el agente para un concepto, completa (las reglas de nombres juzgan si es
 * una sola oración, D-050): una línea sin cierre de comentario ni escapes Unicode, que va tal cual al
 * Javadoc de la clase (D-005).
 */
public final class ParsedResponsibility {

    private final String text;

    ParsedResponsibility(String text) {
        this.text = text;
    }

    public void installAsJavadocOf(NodeWithJavadoc<?> node) {
        node.setJavadocComment(text);
    }

    @Override
    public String toString() {
        return text;
    }
}
