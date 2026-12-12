package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * El symbol solver no pudo resolver una expresión de la clase que se mide (D-036). Quien mide decide
 * qué significa: en una consulta o en la foto resultante de una escritura que no compila es un
 * rechazo {@code UNRESOLVED_TYPE} ({@link #asRejection()}); en una foto resultante que javac compila
 * es un límite del analizador ({@link #asAnalyzerLimit()}); en la foto de partida, una métrica no
 * medible ({@link #asUnmeasuredMetrics()}, D-042).
 */
public final class UnresolvedSymbolException extends RuntimeException {

    private final String measuredClass;
    private final int line;
    private final String expression;

    UnresolvedSymbolException(String measuredClass, int line, String expression, RuntimeException cause) {
        super("No se pudo resolver '" + expression + "' (línea " + line + ") al medir " + measuredClass, cause);
        this.measuredClass = measuredClass;
        this.line = line;
        this.expression = expression;
    }

    /** {@code UNRESOLVED_TYPE}: falla cerrado (D-002). */
    public RejectedException asRejection() {
        return new RejectedException(evidenced(Rejection.of(RuleId.UNRESOLVED_TYPE,
                        "No se pudo resolver '" + expression + "' al medir " + measuredClass
                                + "; sin tipos resueltos no se pueden calcular las métricas."))
                .requiring("Declarar o corregir el tipo que falta con las operaciones del protocolo.")
                .notValid("usar tipos que no existen en el dominio ni en el JDK"));
    }

    /**
     * {@code UNRESOLVED_TYPE} cuando javac compila el resultado: el código es Java válido y el que no
     * puede es el analizador del servidor. Sigue fallando cerrado, pero lo dice y sugiere escalar.
     */
    public RejectedException asAnalyzerLimit() {
        return new RejectedException(evidenced(Rejection.of(RuleId.UNRESOLVED_TYPE,
                        "El resultado compila con javac, pero el analizador del servidor no pudo resolver '"
                                + expression + "' al medir " + measuredClass
                                + ". Es un límite del analizador, no un error del código; sin tipos resueltos el"
                                + " servidor no puede verificar las reglas y no escribe (falla cerrado)."))
                .withSubcode("ANALYZER_LIMIT")
                .requiring("Escribir la expresión de otra forma equivalente o pedir revisión humana con escalate,"
                        + " citando esta expresión.")
                .notValid("reintentar la misma operación sin cambios", "esconder la expresión en otra clase"));
    }

    /** Las cuatro métricas de clase en {@code null} y la expresión que impidió medirlas. */
    public Map<String, Object> asUnmeasuredMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("tcc", null);
        metrics.put("woc", null);
        metrics.put("wmc", null);
        metrics.put("atfd", null);
        metrics.put("unmeasurable", "no se pudo resolver '" + expression + "' (línea " + line + ")");
        return Collections.unmodifiableMap(metrics);
    }

    private Rejection evidenced(Rejection rejection) {
        return rejection.withEvidence(Map.of("class", measuredClass, "line", line, "expression", expression));
    }
}
