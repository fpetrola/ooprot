package com.github.fpetrola.ooprot.outcome;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * La operación fue rechazada y no se escribió nada. La primera violación es la principal (la que
 * encontró primero el pipeline); {@code violations[]} las trae todas (OPERACIONES.md §2).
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
        violations.getFirst().describeAsPrimaryOn(response);
        response.put("violations", violations.stream().map(Rejection::asViolation).toList());
        return writer.failure(Collections.unmodifiableMap(response));
    }
}
