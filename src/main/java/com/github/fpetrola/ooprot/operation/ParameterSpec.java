package com.github.fpetrola.ooprot.operation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.RejectedException;

/**
 * Parámetros que acepta una operación. Es inmutable: cada {@code with...} devuelve otra
 * especificación. Se representa como JSON Schema para publicarse en {@code tools/list} y valida
 * la forma de cada pedido (el SDK no lo hace, D-012).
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

    /**
     * Verifica que el pedido tenga los obligatorios, que cada argumento sea del tipo declarado y que
     * no haya argumentos sin declarar. Si no, rechaza con {@code INVALID_INPUT} y todas las violaciones.
     */
    public void validate(OperationRequest request) {
        List<Rejection> violations = new ArrayList<>();
        request.forEachArgument((name, value) -> parameterNamed(name)
                .ifPresentOrElse(parameter -> parameter.check(value, violations), () -> violations.add(undeclared(name))));
        parameters.forEach(parameter -> parameter.checkPresence(request, violations));
        if (!violations.isEmpty()) {
            throw new RejectedException(violations);
        }
    }

    private Optional<Parameter> parameterNamed(String name) {
        return parameters.stream().filter(parameter -> parameter.name().equals(name)).findFirst();
    }

    private Rejection undeclared(String name) {
        List<String> accepted = parameters.stream().map(Parameter::name).toList();
        return Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + name + "' no existe en esta operación.")
                .withEvidence(Map.of("argument", name))
                .requiring("Usar solo los argumentos de la operación: " + accepted + ".");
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

        void check(Object value, List<Rejection> violations) {
            if (value != null && !(value instanceof String)) {
                violations.add(Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + name + "' debe ser texto.")
                        .withEvidence(Map.of("argument", name, "expected", jsonType))
                        .requiring("Reenviar '" + name + "' como texto: " + description));
            }
        }

        void checkPresence(OperationRequest request, List<Rejection> violations) {
            if (mandatory && request.text(name).isEmpty()) {
                violations.add(Rejection.of(RuleId.INVALID_INPUT, "Falta el argumento obligatorio '" + name + "'.")
                        .withEvidence(Map.of("argument", name))
                        .requiring("Reenviar la operación con '" + name + "': " + description));
            }
        }
    }
}
