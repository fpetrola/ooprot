package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Respuesta exitosa de una consulta: {@code op}, {@code status: "ok"} y los campos propios de la consulta. */
public final class Ok implements Outcome {

    private final OperationId operation;
    private final Map<String, Object> fields;

    public Ok(OperationId operation, Map<String, Object> fields) {
        this.operation = operation;
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "ok");
        response.putAll(fields);
        return writer.success(Collections.unmodifiableMap(response));
    }
}
