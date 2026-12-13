package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Una operación de control que no toca código pero deja un registro (hoy, {@code escalate}): responde
 * {@code applied} con otra forma que una escritura, {@code file} (relativo al workspace) y el {@code opId} de la
 * ejecución, que es el mismo de su línea en la bitácora.
 */
public final class Recorded implements Outcome {

    private final OperationId operation;
    private final String file;
    private final UUID executionId;

    public Recorded(OperationId operation, String file, UUID executionId) {
        this.operation = operation;
        this.file = file;
        this.executionId = executionId;
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "applied");
        response.put("file", file);
        response.put("opId", executionId.toString());
        return writer.success(Collections.unmodifiableMap(response));
    }
}
