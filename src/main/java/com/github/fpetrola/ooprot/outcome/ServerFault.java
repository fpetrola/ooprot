package com.github.fpetrola.ooprot.outcome;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Falla interna del servidor mientras atendía una operación: no es un rechazo del protocolo y
 * nunca escribe nada. Se responde {@code status: "error"}, {@code rule: "INTERNAL_ERROR"} (D-009)
 * con un texto genérico y el {@code opId} de la ejecución: el mensaje de la excepción puede tener
 * rutas del host, así que solo va al log del servidor y, si la falla ocurrió en una escritura, a la
 * bitácora (D-031). El texto dice dónde quedó el detalle.
 */
public final class ServerFault implements Outcome {

    private static final String RULE = "INTERNAL_ERROR";

    private final OperationId operation;
    private final UUID executionId;
    private final String detail;
    private final String detailDestination;

    private ServerFault(OperationId operation, UUID executionId, Throwable cause, String detailDestination) {
        this.operation = operation;
        this.executionId = executionId;
        this.detailDestination = detailDestination;
        this.detail = cause.getMessage() == null ? cause.getClass().getName()
                : cause.getClass().getName() + ": " + cause.getMessage();
    }

    /** Falla de una escritura: el detalle queda en el log y en la bitácora. */
    public static ServerFault journaled(OperationId operation, UUID executionId, Throwable cause) {
        return new ServerFault(operation, executionId, cause, "en el log del servidor y en la bitácora");
    }

    /** Falla fuera del pipeline (una consulta): el detalle solo queda en el log del servidor. */
    public static ServerFault loggedOnly(OperationId operation, UUID executionId, Throwable cause) {
        return new ServerFault(operation, executionId, cause, "en el log del servidor");
    }

    @Override
    public <T> T renderOn(ResponseWriter<T> writer) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("op", operation.toString());
        response.put("status", "error");
        response.put("rule", RULE);
        response.put("reason", "Falla interna del servidor; no se escribió nada. El detalle quedó "
                + detailDestination + " con opId " + executionId + ".");
        response.put("opId", executionId.toString());
        return writer.internalFailure(response, detail);
    }
}
