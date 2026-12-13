package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Respuesta exitosa de una consulta o de un {@code validateSession} que pasa: {@code op}, {@code status: "ok"}, los
 * campos propios y, si hay, las señales que no bloquearon ({@code signals[]}, con la forma de {@code violations[]}).
 */
public final class Ok implements Outcome {

    private final OperationId operation;
    private final Map<String, Object> fields;
    private final List<Rejection> signals;

    public Ok(OperationId operation, Map<String, Object> fields) {
        this(operation, fields, List.of());
    }

    /** Con las violaciones de severidad {@code warning} o {@code human_review} que no impidieron responder {@code ok}. */
    public Ok(OperationId operation, Map<String, Object> fields, List<Rejection> signals) {
        this.operation = operation;
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        this.signals = List.copyOf(signals);
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "ok");
        response.putAll(fields);
        if (!signals.isEmpty()) {
            response.put("signals", signals.stream().map(Rejection::asViolation).toList());
        }
        return writer.success(Collections.unmodifiableMap(response));
    }
}
