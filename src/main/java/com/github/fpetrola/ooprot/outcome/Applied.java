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
    private final Map<String, Object> session;
    private final List<Map<String, Object>> next;
    private final Map<String, Object> report;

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
        this(operation, files, metricsBefore, metricsAfter, timings, signals, Map.of(), List.of(), Map.of());
    }

    private Applied(OperationId operation, List<String> files, Map<String, Map<String, Object>> metricsBefore,
            Map<String, Map<String, Object>> metricsAfter, Timings timings, List<Rejection> signals,
            Map<String, Object> session, List<Map<String, Object>> next, Map<String, Object> report) {
        this.report = Collections.unmodifiableMap(new LinkedHashMap<>(report));
        this.session = Map.copyOf(session);
        this.next = List.copyOf(next);
        this.signals = List.copyOf(signals);
        this.operation = operation;
        this.files = List.copyOf(files);
        this.metricsBefore = Collections.unmodifiableMap(new LinkedHashMap<>(metricsBefore));
        this.metricsAfter = Collections.unmodifiableMap(new LinkedHashMap<>(metricsAfter));
        this.timings = timings;
    }

    /** La misma escritura, informando el estado de la sesión después de ella ({@code session}, D-086). */
    public Applied withSession(Map<String, Object> status) {
        return new Applied(operation, files, metricsBefore, metricsAfter, timings, signals, status, next, report);
    }

    /**
     * La misma escritura con lo que queda a criterio del agente ({@code next}, 9b.3): sugerencias que el servidor no
     * aplica solo, como quitar una bandera que quedó sin emisores o revisar un mensaje que lanza en casi todos los casos.
     */
    public Applied withNext(List<Map<String, Object>> suggestions) {
        return new Applied(operation, files, metricsBefore, metricsAfter, timings, signals, session, suggestions, report);
    }

    /**
     * La misma escritura con campos propios de la operación (D-158: {@code redefinition}), que van en la respuesta y en la
     * línea de bitácora.
     */
    public Applied withReport(Map<String, Object> fields) {
        return new Applied(operation, files, metricsBefore, metricsAfter, timings, signals, session, next, fields);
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
        response.putAll(report);
        if (!signals.isEmpty()) {
            response.put("signals", signals.stream().map(Rejection::asViolation).toList());
        }
        if (!next.isEmpty()) {
            response.put("next", next);
        }
        if (!session.isEmpty()) {
            response.put("session", session);
        }
        return writer.success(Collections.unmodifiableMap(response));
    }
}
