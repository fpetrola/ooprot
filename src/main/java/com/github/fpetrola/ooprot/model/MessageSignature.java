package com.github.fpetrola.ooprot.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Un mensaje público de un tipo del dominio: selector, tipos de los parámetros y de retorno (tal como
 * se escriben; {@code void} si no devuelve nada) y si es estático.
 */
public final class MessageSignature {

    private final Selector selector;
    private final List<TypeName> parameterTypes;
    private final TypeName returnType;
    private final boolean isStatic;

    public MessageSignature(Selector selector, List<TypeName> parameterTypes, TypeName returnType, boolean isStatic) {
        this.selector = selector;
        this.parameterTypes = List.copyOf(parameterTypes);
        this.returnType = returnType;
        this.isStatic = isStatic;
    }

    /** {@code {"selector", "arity", "params", "returns", "static"}}, como en {@code mcp2.md}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("selector", selector.toString());
        json.put("arity", parameterTypes.size());
        json.put("params", parameterTypes.stream().map(TypeName::toString).toList());
        json.put("returns", returnType.toString());
        json.put("static", isStatic);
        return Collections.unmodifiableMap(json);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof MessageSignature that && selector.equals(that.selector)
                && parameterTypes.equals(that.parameterTypes) && returnType.equals(that.returnType) && isStatic == that.isStatic;
    }

    @Override
    public int hashCode() {
        return selector.hashCode() * 31 + parameterTypes.hashCode();
    }

    @Override
    public String toString() {
        return selector + "/" + parameterTypes.size();
    }
}
