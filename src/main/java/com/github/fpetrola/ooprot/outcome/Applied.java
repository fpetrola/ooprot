package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La escritura se aplicó: archivos escritos (relativos al workspace), métricas antes y después de
 * cada clase tocada (por nombre calificado: {@code tcc}, {@code woc}, {@code wmc}, {@code atfd}) y
 * tiempos por etapa. Una clase nueva solo aparece en {@code after}; una borrada, solo en {@code before}.
 */
public final class Applied implements Outcome {

    private final OperationId operation;
    private final List<String> files;
    private final Map<String, Map<String, Object>> metricsBefore;
    private final Map<String, Map<String, Object>> metricsAfter;
    private final Timings timings;
    private final List<Rejection> signals;

    public Applied(OperationId operation, List<String> files, Timings timings) {
        this(operation, files, Map.of(), Map.of(), timings);
    }

    public Applied(OperationId operation, List<String> files, Map<String, Map<String, Object>> metricsBefore,
            Map<String, Map<String, Object>> metricsAfter, Timings timings) {
        this(operation, files, metricsBefore, metricsAfter, timings, List.of());
    }

    /**
     * Con las violaciones que no bloquearon (advertencias y revisiones humanas), que viajan en
     * {@code signals[]} con la misma forma que {@code violations[]} de un rechazo.
     */
    public Applied(OperationId operation, List<String> files, Map<String, Map<String, Object>> metricsBefore,
            Map<String, Map<String, Object>> metricsAfter, Timings timings, List<Rejection> signals) {
        this.signals = List.copyOf(signals);
        this.operation = operation;
        this.files = List.copyOf(files);
        this.metricsBefore = Collections.unmodifiableMap(new LinkedHashMap<>(metricsBefore));
        this.metricsAfter = Collections.unmodifiableMap(new LinkedHashMap<>(metricsAfter));
        this.timings = timings;
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "applied");
        response.put("files", files);
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("before", metricsBefore);
        metrics.put("after", metricsAfter);
        response.put("metrics", Collections.unmodifiableMap(metrics));
        response.put("timings", timings.asJsonObject());
        if (!signals.isEmpty()) {
            response.put("signals", signals.stream().map(Rejection::asViolation).toList());
        }
        return writer.success(Collections.unmodifiableMap(response));
    }
}
