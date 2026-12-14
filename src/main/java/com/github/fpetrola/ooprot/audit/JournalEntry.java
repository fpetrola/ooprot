package com.github.fpetrola.ooprot.audit;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.outcome.Timings;

/**
 * Una línea de la bitácora: identificador de la ejecución ({@code opId}), instante UTC, operación,
 * argumentos tal como llegaron, resultado, regla que rechazó (o nulo), archivos, métricas antes y
 * después (solo si se aplicó), las señales que no bloquearon ({@code signals}, solo si hay), tiempos y, en una falla interna, el detalle técnico que no se le
 * devuelve al cliente ({@code detail}). Con los
 * argumentos se puede rejugar la secuencia que reprodujo un leak (plan, §8.4).
 */
public final class JournalEntry {

    private static final String DETAIL = "detail";
    private static final String METRICS = "metrics";
    private static final String SIGNALS = "signals";
    /** Lo que deja un {@code validateSession} exitoso (las clases que validó y, si validó todo el dominio, {@code scope}) una escalación (su archivo) y una redefinición ({@code redefinition}, D-158: intención, razón y los dos cuerpos). */
    private static final List<String> CONTROL_FIELDS = List.of("touched", "scope", "file", "redefinition", "removed");

    private final UUID executionId;
    private final Instant at;
    private final Map<String, Object> arguments;
    private final Map<String, Object> response;
    private final Timings timings;

    public JournalEntry(UUID executionId, Instant at, Map<String, Object> arguments, Outcome outcome, Timings timings) {
        this.executionId = executionId;
        this.at = at;
        this.arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
        this.response = outcome.renderOn(new Capture());
        this.timings = timings;
    }

    Map<String, Object> asJsonObject() {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("opId", executionId.toString());
        line.put("at", at.toString());
        line.put("op", response.get("op"));
        line.put("args", arguments);
        line.put("status", response.get("status"));
        line.put("rule", response.get("rule"));
        line.put("files", response.getOrDefault("files", List.of()));
        if (response.containsKey(METRICS)) {
            line.put(METRICS, response.get(METRICS));
        }
        CONTROL_FIELDS.stream().filter(response::containsKey).forEach(field -> line.put(field, response.get(field)));
        if (response.containsKey(SIGNALS)) {
            line.put(SIGNALS, response.get(SIGNALS));
        }
        if (response.containsKey(DETAIL)) {
            line.put(DETAIL, response.get(DETAIL));
        }
        line.put("timings", timings.asJsonObject());
        return line;
    }

    /** La bitácora toma la misma representación que recibe el cliente, sin importar el tipo de resultado. */
    private static final class Capture implements ResponseWriter<Map<String, Object>> {

        @Override
        public Map<String, Object> success(Map<String, Object> response) {
            return response;
        }

        @Override
        public Map<String, Object> failure(Map<String, Object> response) {
            return response;
        }

        @Override
        public Map<String, Object> internalFailure(Map<String, Object> response, String detail) {
            Map<String, Object> withDetail = new LinkedHashMap<>(response);
            withDetail.put(DETAIL, detail);
            return withDetail;
        }
    }
}
