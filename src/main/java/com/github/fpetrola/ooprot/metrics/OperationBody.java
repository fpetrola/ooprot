package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayList;
import java.util.List;

import com.github.javaparser.ast.Node;

/**
 * Los nodos del cuerpo de una operación (método, constructor, inicializador) que son código de la
 * clase medida: todos, incluidos los cuerpos de lambdas, de clases anónimas y de clases locales
 * (E-038, D-036).
 */
final class OperationBody {

    private final Node body;

    OperationBody(Node body) {
        this.body = body;
    }

    /** El cuerpo mismo (un inicializador de campo puede ser una lambda o un acceso) y todos sus descendientes. */
    List<Node> nodes() {
        List<Node> nodes = new ArrayList<>(List.of(body));
        collect(body, nodes);
        return nodes;
    }

    private static void collect(Node parent, List<Node> nodes) {
        for (Node child : parent.getChildNodes()) {
            nodes.add(child);
            collect(child, nodes);
        }
    }
}
