package com.github.fpetrola.ooprot.operation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Argumentos con los que el agente invoca una operación, tal como llegan del protocolo.
 * Se validan en la etapa de parseo del pipeline (Fase 1).
 */
public final class OperationRequest {

    private final Map<String, Object> arguments;

    public OperationRequest(Map<String, Object> arguments) {
        this.arguments = Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }

    @Override
    public String toString() {
        return "OperationRequest" + arguments;
    }
}
