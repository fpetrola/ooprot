package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La escritura se aplicó: archivos escritos (relativos al workspace), métricas antes y después y
 * tiempos por etapa. Las métricas llegan con la Fase 2; hasta entonces van vacías.
 */
public final class Applied implements Outcome {

    private final OperationId operation;
    private final List<String> files;
    private final Timings timings;

    public Applied(OperationId operation, List<String> files, Timings timings) {
        this.operation = operation;
        this.files = List.copyOf(files);
        this.timings = timings;
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "applied");
        response.put("files", files);
        response.put("metrics", Map.of("before", Map.of(), "after", Map.of()));
        response.put("timings", timings.asJsonObject());
        return writer.success(Collections.unmodifiableMap(response));
    }
}
