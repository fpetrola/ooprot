package com.github.fpetrola.ooprot.outcome;

import java.util.ArrayList;
import java.util.List;

/**
 * Señal de que una etapa (o una pieza que la ayuda: el parser de fragmentos, la foto del dominio)
 * rechaza la operación. El pipeline la convierte en {@link Rejected}; nunca llega al cliente como
 * excepción.
 */
public final class RejectedException extends RuntimeException {

    private final transient List<Rejection> violations;

    public RejectedException(Rejection first, Rejection... more) {
        this(join(first, more));
    }

    public RejectedException(List<Rejection> violations) {
        super(violations.isEmpty() ? "" : violations.getFirst().toString());
        if (violations.isEmpty()) {
            throw new IllegalArgumentException("Un rechazo necesita al menos una violación");
        }
        this.violations = List.copyOf(violations);
    }

    /** El mismo rechazo con esa violación primero (la principal): {@code OUT_OF_CHANNEL} antes que las reglas (D-167). */
    public RejectedException precededBy(Rejection first) {
        List<Rejection> all = new ArrayList<>();
        all.add(first);
        all.addAll(violations);
        return new RejectedException(all);
    }

    public Rejected outcomeFor(OperationId operation) {
        return new Rejected(operation, violations);
    }

    private static List<Rejection> join(Rejection first, Rejection... more) {
        List<Rejection> all = new ArrayList<>();
        all.add(first);
        all.addAll(List.of(more));
        return all;
    }
}
