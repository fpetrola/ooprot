package com.github.fpetrola.ooprot.operation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parámetros que acepta una operación. Es inmutable: cada {@code with...} devuelve otra
 * especificación. Se representa como JSON Schema para publicarse en {@code tools/list}.
 */
public final class ParameterSpec {

    private final List<Parameter> parameters;

    private ParameterSpec(List<Parameter> parameters) {
        this.parameters = List.copyOf(parameters);
    }

    public static ParameterSpec none() {
        return new ParameterSpec(List.of());
    }

    public ParameterSpec withOptionalText(String name, String description) {
        return with(new Parameter(name, "string", description, false));
    }

    public ParameterSpec withRequiredText(String name, String description) {
        return with(new Parameter(name, "string", description, true));
    }

    public Map<String, Object> jsonSchema() {
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();
        parameters.forEach(parameter -> parameter.addTo(properties, required));

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", Collections.unmodifiableMap(properties));
        schema.put("required", List.copyOf(required));
        schema.put("additionalProperties", false);
        return Collections.unmodifiableMap(schema);
    }

    private ParameterSpec with(Parameter parameter) {
        List<Parameter> extended = new ArrayList<>(parameters);
        extended.add(parameter);
        return new ParameterSpec(extended);
    }

    private record Parameter(String name, String jsonType, String description, boolean mandatory) {

        void addTo(Map<String, Object> properties, List<String> required) {
            Map<String, Object> property = new LinkedHashMap<>();
            property.put("type", jsonType);
            property.put("description", description);
            properties.put(name, Collections.unmodifiableMap(property));
            if (mandatory) {
                required.add(name);
            }
        }
    }
}
