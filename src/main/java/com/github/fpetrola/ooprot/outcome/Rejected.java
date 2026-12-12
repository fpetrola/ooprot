package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La operación fue rechazada y no se escribió nada. La principal es la primera violación de severidad
 * {@code error} en el orden del pipeline; {@code violations[]} las trae todas, también las que no
 * bloquean (OPERACIONES.md §2, plan §5.4).
 */
public final class Rejected implements Outcome {

    private final OperationId operation;
    private final List<Rejection> violations;

    public Rejected(OperationId operation, List<Rejection> violations) {
        if (violations.isEmpty()) {
            throw new IllegalArgumentException("Un rechazo necesita al menos una violación");
        }
        this.operation = operation;
        this.violations = List.copyOf(violations);
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "rejected");
        violations.stream().filter(Rejection::isError).findFirst().orElse(violations.getFirst())
                .describeAsPrimaryOn(response);
        response.put("violations", violations.stream().map(Rejection::asViolation).toList());
        return writer.failure(Collections.unmodifiableMap(response));
    }
}
