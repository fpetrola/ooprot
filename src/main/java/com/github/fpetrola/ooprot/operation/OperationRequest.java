package com.github.fpetrola.ooprot.operation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.RejectedException;

/**
 * Argumentos con los que el agente invoca una operación, tal como llegan del protocolo. Su forma
 * se valida contra el {@link ParameterSpec} de la operación en la etapa de parseo del pipeline. Un
 * objeto dentro de una lista se entrega como otro pedido que conoce su ruta ({@code messages[0]}), para
 * que cada rechazo nombre el argumento exacto.
 */
public final class OperationRequest {

    private final Map<String, Object> arguments;
    private final String path;

    public OperationRequest(Map<String, Object> arguments) {
        this(arguments, "");
    }

    private OperationRequest(Map<String, Object> arguments, String path) {
        this.arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
        this.path = path;
    }

    /** El texto del argumento, o vacío si falta, es nulo o no es texto. */
    public Optional<String> text(String name) {
        return arguments.get(name) instanceof String text ? Optional.of(text) : Optional.empty();
    }

    /** El texto de un argumento obligatorio; si falta, rechaza con {@code INVALID_INPUT}. */
    public String requiredText(String name) {
        return text(name).orElseThrow(() -> new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "Falta el argumento obligatorio '" + pathOf(name) + "'.")
                .withEvidence(Map.of("argument", pathOf(name)))
                .requiring("Reenviar la operación con el argumento '" + pathOf(name) + "' como texto.")));
    }

    /** Una bandera; falta o no es booleana: {@code false}. */
    public boolean flag(String name) {
        return Boolean.TRUE.equals(arguments.get(name));
    }

    /**
     * Un entero no negativo opcional (Fase 9, {@code arity} de {@code removeMethod}); falta: vacío. La forma la valida
     * antes el {@link ParameterSpec}.
     */
    public java.util.OptionalInt count(String name) {
        return arguments.get(name) instanceof Number number ? java.util.OptionalInt.of(number.intValue())
                : java.util.OptionalInt.empty();
    }

    /** Si el argumento vino (no nulo). */
    public boolean has(String name) {
        return arguments.get(name) != null;
    }

    /** Los objetos de una lista como pedidos anidados (vacía si falta). */
    public List<OperationRequest> objects(String name) {
        List<OperationRequest> objects = new ArrayList<>();
        List<?> items = arguments.get(name) instanceof List<?> list ? list : List.of();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) instanceof Map<?, ?> object) {
                objects.add(nested(object, pathOf(name) + "[" + i + "]"));
            }
        }
        return List.copyOf(objects);
    }

    /** Los textos de una lista (vacía si falta). */
    public List<String> texts(String name) {
        return indexedTexts(name, (itemPath, text) -> text);
    }

    /** Cada texto de una lista convertido con su ruta ({@code invariants[1]}), en orden. */
    public <R> List<R> indexedTexts(String name, BiFunction<String, String, R> conversion) {
        List<R> converted = new ArrayList<>();
        List<?> items = arguments.get(name) instanceof List<?> list ? list : List.of();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) instanceof String text) {
                converted.add(conversion.apply(pathOf(name) + "[" + i + "]", text));
            }
        }
        return List.copyOf(converted);
    }

    /** Un objeto de textos, en el orden en que llegó (vacío si falta). */
    public Map<String, String> textMap(String name) {
        Map<String, String> texts = new LinkedHashMap<>();
        if (arguments.get(name) instanceof Map<?, ?> map) {
            map.forEach((key, value) -> {
                if (value instanceof String text) {
                    texts.put(String.valueOf(key), text);
                }
            });
        }
        return Collections.unmodifiableMap(texts);
    }

    /** Cada elemento de una lista de textos u objetos, convertido según su forma, en orden. */
    public <R> List<R> textsOrObjects(String name, Function<String, R> fromText, Function<OperationRequest, R> fromObject) {
        return textsOrObjects(name, (itemPath, text) -> fromText.apply(text), fromObject);
    }

    /** Como {@link #textsOrObjects(String, Function, Function)}, con la ruta de cada texto. */
    public <R> List<R> textsOrObjects(String name, BiFunction<String, String, R> fromText,
            Function<OperationRequest, R> fromObject) {
        List<R> converted = new ArrayList<>();
        List<?> items = arguments.get(name) instanceof List<?> list ? list : List.of();
        for (int i = 0; i < items.size(); i++) {
            String itemPath = pathOf(name) + "[" + i + "]";
            if (items.get(i) instanceof String text) {
                converted.add(fromText.apply(itemPath, text));
            } else if (items.get(i) instanceof Map<?, ?> object) {
                converted.add(fromObject.apply(nested(object, itemPath)));
            }
        }
        return List.copyOf(converted);
    }

    /** La ruta completa de un argumento de este pedido ({@code messages[0].body}), para nombrarlo en un rechazo. */
    public String pathOf(String name) {
        return path.isEmpty() ? name : path + "." + name;
    }

    /** Los argumentos tal como llegaron, para la bitácora. */
    public Map<String, Object> asJsonObject() {
        return arguments;
    }

    private static OperationRequest nested(Map<?, ?> object, String path) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        object.forEach((key, value) -> arguments.put(String.valueOf(key), value));
        return new OperationRequest(arguments, path);
    }

    @Override
    public String toString() {
        return "OperationRequest" + (path.isEmpty() ? "" : "@" + path) + arguments;
    }
}
