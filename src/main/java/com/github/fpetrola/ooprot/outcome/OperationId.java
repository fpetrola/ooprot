package com.github.fpetrola.ooprot.outcome;

import java.util.regex.Pattern;

/**
 * Nombre de una operación del protocolo ({@code describeModel}, {@code defineConcept}): el mismo
 * que publica la herramienta MCP y que viaja como {@code op} en cada respuesta. Vive en
 * {@code outcome} porque todo resultado sabe a qué operación responde (DECISIONS D-022).
 */
public final class OperationId {

    private static final Pattern LOWER_CAMEL_CASE = Pattern.compile("[a-z][A-Za-z0-9]*");

    private final String name;

    public OperationId(String name) {
        if (!LOWER_CAMEL_CASE.matcher(name).matches()) {
            throw new IllegalArgumentException("Nombre de operación inválido: '" + name + "'");
        }
        this.name = name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof OperationId that && name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
