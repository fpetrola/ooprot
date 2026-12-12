package com.github.fpetrola.ooprot.operation.modeling;

import java.util.Map;

import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * Un argumento con la forma correcta pero un valor que la operación no acepta (una lista vacía, una
 * visibilidad desconocida, nombres repetidos): {@code INVALID_INPUT}, con la misma evidencia que los
 * fragmentos que rechaza el {@code SnippetParser}.
 */
final class InvalidArgument {

    private final String argument;
    private final String value;
    private final String expected;

    InvalidArgument(String argument, String value, String expected) {
        this.argument = argument;
        this.value = value;
        this.expected = expected;
    }

    RejectedException exception() {
        return new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "El argumento '" + argument + "' no es válido: se esperaba " + expected + ".")
                .withEvidence(Map.of("argument", argument, "value", value, "expected", expected))
                .requiring("Corregir '" + argument + "': " + expected + "."));
    }
}
