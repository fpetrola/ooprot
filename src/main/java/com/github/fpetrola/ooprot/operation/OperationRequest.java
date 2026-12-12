package com.github.fpetrola.ooprot.operation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.RejectedException;

/**
 * Argumentos con los que el agente invoca una operación, tal como llegan del protocolo. Su forma
 * se valida contra el {@link ParameterSpec} de la operación en la etapa de parseo del pipeline.
 */
public final class OperationRequest {

    private final Map<String, Object> arguments;

    public OperationRequest(Map<String, Object> arguments) {
        this.arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    /** El texto del argumento, o vacío si falta, es nulo o no es texto. */
    public Optional<String> text(String name) {
        return arguments.get(name) instanceof String text ? Optional.of(text) : Optional.empty();
    }

    /** El texto de un argumento obligatorio; si falta, rechaza con {@code INVALID_INPUT}. */
    public String requiredText(String name) {
        return text(name).orElseThrow(() -> new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "Falta el argumento obligatorio '" + name + "'.")
                .withEvidence(Map.of("argument", name))
                .requiring("Reenviar la operación con el argumento '" + name + "' como texto.")));
    }

    /** Los argumentos tal como llegaron, para la bitácora. */
    public Map<String, Object> asJsonObject() {
        return arguments;
    }

    void forEachArgument(BiConsumer<String, Object> action) {
        arguments.forEach(action);
    }

    @Override
    public String toString() {
        return "OperationRequest" + arguments;
    }
}
