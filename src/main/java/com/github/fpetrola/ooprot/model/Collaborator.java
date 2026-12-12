package com.github.fpetrola.ooprot.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Un colaborador de un concepto: un campo de instancia, con su nombre y su tipo tal como se escribe. */
public final class Collaborator {

    private final String name;
    private final TypeName type;

    public Collaborator(String name, TypeName type) {
        this.name = name;
        this.type = type;
    }

    /** {@code {"name": ..., "type": ...}}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("name", name);
        json.put("type", type.toString());
        return Collections.unmodifiableMap(json);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Collaborator that && name.equals(that.name) && type.equals(that.type);
    }

    @Override
    public int hashCode() {
        return 31 * name.hashCode() + type.hashCode();
    }

    @Override
    public String toString() {
        return name + ": " + type;
    }
}
