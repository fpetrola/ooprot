package com.github.fpetrola.ooprot.metrics;

import java.util.ArrayList;
import java.util.List;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

/**
 * Los nodos del cuerpo de una operación (método o constructor) que son código de la clase medida:
 * incluye los cuerpos de las lambdas y excluye las clases locales y los cuerpos de clases anónimas,
 * que son otras clases (D-036).
 */
final class OperationBody {

    private final Node body;

    OperationBody(Node body) {
        this.body = body;
    }

    List<Node> nodes() {
        List<Node> nodes = new ArrayList<>();
        collect(body, nodes);
        return nodes;
    }

    private static void collect(Node parent, List<Node> nodes) {
        for (Node child : parent.getChildNodes()) {
            boolean anotherClass = child instanceof TypeDeclaration<?>
                    || child instanceof BodyDeclaration<?> && parent instanceof ObjectCreationExpr;
            if (!anotherClass) {
                nodes.add(child);
                collect(child, nodes);
            }
        }
    }
}
