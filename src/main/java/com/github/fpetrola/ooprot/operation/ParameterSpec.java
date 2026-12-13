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
 * la forma de cada pedido (el SDK no lo hace, D-012). Desde la Fase 4 admite, además de textos,
 * banderas, listas de textos, listas de objetos con sus propios campos, mapas de textos y listas cuyos
 * elementos son un texto o un objeto (D-056); cada problema de un elemento anidado nombra su ruta
 * ({@code messages[0].body}).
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
        return with(new Parameter(name, description, false, new TextShape()));
    }

    public ParameterSpec withRequiredText(String name, String description) {
        return with(new Parameter(name, description, true, new TextShape()));
    }

    /** Un {@code true}/{@code false} opcional; ausente vale {@code false}. */
    public ParameterSpec withOptionalFlag(String name, String description) {
        return with(new Parameter(name, description, false, new FlagShape()));
    }

    /** Un entero mayor o igual que cero, opcional (Fase 9). */
    public ParameterSpec withOptionalCount(String name, String description) {
        return with(new Parameter(name, description, false, new CountShape()));
    }

    public ParameterSpec withRequiredTextList(String name, String description) {
        return with(new Parameter(name, description, true, new ListShape(new TextShape())));
    }

    public ParameterSpec withOptionalTextList(String name, String description) {
        return with(new Parameter(name, description, false, new ListShape(new TextShape())));
    }

    /** Una lista (obligatoria, puede estar vacía) de objetos con los campos de {@code fields}. */
    public ParameterSpec withRequiredObjectList(String name, String description, ParameterSpec fields) {
        return with(new Parameter(name, description, true, new ListShape(new ObjectShape(fields))));
    }

    public ParameterSpec withOptionalObjectList(String name, String description, ParameterSpec fields) {
        return with(new Parameter(name, description, false, new ListShape(new ObjectShape(fields))));
    }

    /** Un objeto con claves libres y valores de texto ({@code {"Libreria": "cajero"}}). */
    public ParameterSpec withOptionalTextMap(String name, String description) {
        return with(new Parameter(name, description, false, new TextMapShape()));
    }

    /** Una lista cuyos elementos son un texto (forma corta) o un objeto con los campos de {@code fields}. */
    public ParameterSpec withRequiredTextOrObjectList(String name, String description, ParameterSpec fields) {
        return with(new Parameter(name, description, true, new ListShape(new TextOrObjectShape(fields))));
    }

    public ParameterSpec withOptionalTextOrObjectList(String name, String description, ParameterSpec fields) {
        return with(new Parameter(name, description, false, new ListShape(new TextOrObjectShape(fields))));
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
     * no haya argumentos sin declarar, también dentro de los objetos anidados. Si no, rechaza con
     * {@code INVALID_INPUT} y todas las violaciones.
     */
    public void validate(OperationRequest request) {
        List<Rejection> violations = new ArrayList<>();
        checkObject("", request.asJsonObject(), violations);
        if (!violations.isEmpty()) {
            throw new RejectedException(violations);
        }
    }

    private void checkObject(String prefix, Map<?, ?> arguments, List<Rejection> violations) {
        arguments.forEach((name, value) -> parameterNamed(String.valueOf(name))
                .ifPresentOrElse(parameter -> parameter.check(prefix, value, violations),
                        () -> violations.add(undeclared(prefix + name))));
        parameters.forEach(parameter -> parameter.checkPresence(prefix, arguments, violations));
    }

    private Optional<Parameter> parameterNamed(String name) {
        return parameters.stream().filter(parameter -> parameter.name().equals(name)).findFirst();
    }

    private Rejection undeclared(String path) {
        List<String> accepted = parameters.stream().map(Parameter::name).toList();
        return Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + path + "' no existe en esta operación.")
                .withEvidence(Map.of("argument", path))
                .requiring("Usar solo los argumentos de la operación: " + accepted + ".");
    }

    private ParameterSpec with(Parameter parameter) {
        List<Parameter> extended = new ArrayList<>(parameters);
        extended.add(parameter);
        return new ParameterSpec(extended);
    }

    private static Rejection wrongType(String path, String expected, String description) {
        return Rejection.of(RuleId.INVALID_INPUT, "El argumento '" + path + "' debe ser " + expected + ".")
                .withEvidence(Map.of("argument", path, "expected", expected))
                .requiring("Reenviar '" + path + "' como " + expected + ": " + description);
    }

    private record Parameter(String name, String description, boolean mandatory, Shape shape) {

        void addTo(Map<String, Object> properties, List<String> required) {
            Map<String, Object> property = new LinkedHashMap<>(shape.schema());
            property.put("description", description);
            properties.put(name, Collections.unmodifiableMap(property));
            if (mandatory) {
                required.add(name);
            }
        }

        void check(String prefix, Object value, List<Rejection> violations) {
            if (value != null) {
                shape.check(prefix + name, value, description, violations);
            }
        }

        void checkPresence(String prefix, Map<?, ?> arguments, List<Rejection> violations) {
            if (mandatory && arguments.get(name) == null) {
                violations.add(Rejection.of(RuleId.INVALID_INPUT, "Falta el argumento obligatorio '" + prefix + name + "'.")
                        .withEvidence(Map.of("argument", prefix + name))
                        .requiring("Reenviar la operación con '" + prefix + name + "': " + description));
            }
        }
    }

    /** La forma JSON de un argumento: cómo se publica en el esquema y cómo se verifica un valor. */
    private interface Shape {

        Map<String, Object> schema();

        void check(String path, Object value, String description, List<Rejection> violations);
    }

    private static final class TextShape implements Shape {

        @Override
        public Map<String, Object> schema() {
            return Map.of("type", "string");
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (!(value instanceof String)) {
                violations.add(wrongType(path, "texto", description));
            }
        }
    }

    private static final class FlagShape implements Shape {

        @Override
        public Map<String, Object> schema() {
            return Map.of("type", "boolean");
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (!(value instanceof Boolean)) {
                violations.add(wrongType(path, "true o false", description));
            }
        }
    }

    /** Un entero JSON mayor o igual que cero ({@code 2}; no {@code 2.5}, {@code -1} ni {@code "2"}). */
    private static final class CountShape implements Shape {

        @Override
        public Map<String, Object> schema() {
            return Map.of("type", "integer", "minimum", 0);
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            boolean integral = value instanceof Integer || value instanceof Long || value instanceof Short
                    || value instanceof java.math.BigInteger;
            if (!integral || ((Number) value).longValue() < 0 || ((Number) value).longValue() > Integer.MAX_VALUE) {
                violations.add(wrongType(path, "un entero mayor o igual que 0", description));
            }
        }
    }

    private static final class ListShape implements Shape {

        private final Shape items;

        ListShape(Shape items) {
            this.items = items;
        }

        @Override
        public Map<String, Object> schema() {
            return Map.of("type", "array", "items", items.schema());
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (!(value instanceof List<?> list)) {
                violations.add(wrongType(path, "una lista", description));
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                String itemPath = path + "[" + i + "]";
                if (list.get(i) == null) {
                    violations.add(wrongType(itemPath, "un elemento no nulo", description));
                } else {
                    items.check(itemPath, list.get(i), description, violations);
                }
            }
        }
    }

    private static final class ObjectShape implements Shape {

        private final ParameterSpec fields;

        ObjectShape(ParameterSpec fields) {
            this.fields = fields;
        }

        @Override
        public Map<String, Object> schema() {
            return fields.jsonSchema();
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (value instanceof Map<?, ?> object) {
                fields.checkObject(path + ".", object, violations);
            } else {
                violations.add(wrongType(path, "un objeto", description));
            }
        }
    }

    private static final class TextOrObjectShape implements Shape {

        private final ObjectShape object;

        TextOrObjectShape(ParameterSpec fields) {
            this.object = new ObjectShape(fields);
        }

        @Override
        public Map<String, Object> schema() {
            return Map.of("anyOf", List.of(Map.of("type", "string"), object.schema()));
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (value instanceof Map<?, ?>) {
                object.check(path, value, description, violations);
            } else if (!(value instanceof String)) {
                violations.add(wrongType(path, "un texto o un objeto", description));
            }
        }
    }

    private static final class TextMapShape implements Shape {

        @Override
        public Map<String, Object> schema() {
            return Map.of("type", "object", "additionalProperties", Map.of("type", "string"));
        }

        @Override
        public void check(String path, Object value, String description, List<Rejection> violations) {
            if (!(value instanceof Map<?, ?> map)) {
                violations.add(wrongType(path, "un objeto de textos", description));
                return;
            }
            map.forEach((key, text) -> {
                if (!(text instanceof String)) {
                    violations.add(wrongType(path + "." + key, "texto", description));
                }
            });
        }
    }
}
