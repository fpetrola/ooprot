package com.github.fpetrola.ooprot.parser;

import com.github.fpetrola.ooprot.model.TypeName;
import com.github.javaparser.ast.nodeTypes.NodeWithType;
import com.github.javaparser.ast.type.Type;

/** Un tipo Java que mandó el agente, verificado como un tipo y nada más. */
public final class ParsedType {

    private final Type type;

    ParsedType(Type type) {
        this.type = type;
    }

    public TypeName typeName() {
        return new TypeName(type.toString());
    }

    /** Pone una copia de este tipo como tipo del nodo (un campo, un parámetro, un retorno). */
    public void installAsTypeOf(NodeWithType<?, Type> node) {
        node.setType(type.clone());
    }
}
