package com.github.fpetrola.ooprot.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** El texto de un archivo del dominio tal como está en disco, con el nombre calificado de su clase. */
public final class ClassSource {

    private final String qualifiedName;
    private final String text;

    public ClassSource(String qualifiedName, String text) {
        this.qualifiedName = qualifiedName;
        this.text = text;
    }

    /** {@code {"class": <calificado>, "source": <texto>}}, como responde {@code readSource}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("class", qualifiedName);
        json.put("source", text);
        return Collections.unmodifiableMap(json);
    }
}
