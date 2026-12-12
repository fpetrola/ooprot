package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.javaparser.ast.Node;

/**
 * El symbol solver no pudo resolver una expresión de la clase que se mide o que evalúa una regla
 * (D-036, D-042). Quien analiza decide qué significa: en una consulta es un rechazo
 * {@code UNRESOLVED_TYPE} con un {@code required} neutro ({@link #asQueryRejection()}); en la foto
 * resultante de una escritura que todavía no pasó por javac, {@link #asRejection()}; en una foto
 * resultante que javac compila, un límite del analizador ({@link #asAnalyzerLimit()}); en la foto de
 * partida, una métrica no medible ({@link #asUnmeasuredMetrics()}).
 */
public final class UnresolvedSymbolException extends RuntimeException {

    private final String measuredClass;
    private final int line;
    private final String expression;

    UnresolvedSymbolException(String measuredClass, int line, String expression, RuntimeException cause) {
        super("No se pudo resolver '" + expression + "' (línea " + line + ") al analizar " + measuredClass, cause);
        this.measuredClass = measuredClass;
        this.line = line;
        this.expression = expression;
    }

    /** El solver no pudo resolver {@code node} (su primera línea va como expresión) al analizar la clase dada. */
    public static UnresolvedSymbolException at(String analyzedClass, Node node, RuntimeException cause) {
        return new UnresolvedSymbolException(analyzedClass, node.getBegin().map(position -> position.line).orElse(0),
                firstLine(node), cause);
    }

    /** Si es el mismo símbolo sin resolver que otro: la misma clase y la misma expresión (la línea no cuenta). */
    public boolean sameSymbolAs(UnresolvedSymbolException other) {
        return measuredClass.equals(other.measuredClass) && expression.equals(other.expression);
    }

    /**
     * {@code UNRESOLVED_TYPE} en una consulta: no se sabe si falta un tipo o si el código es válido y el
     * límite es del analizador, así que el {@code required} no afirma ninguna de las dos cosas.
     */
    public RejectedException asQueryRejection() {
        return new RejectedException(evidenced(Rejection.of(RuleId.UNRESOLVED_TYPE,
                        "No se pudo resolver '" + expression + "' al analizar " + measuredClass
                                + "; sin tipos resueltos el servidor no puede responder sobre esta clase."))
                .requiring("Revisar la expresión citada en la evidencia: si usa un tipo que no existe, corregirla con"
                        + " las operaciones del protocolo; si es Java válido, es un límite del analizador: escribirla"
                        + " de otra forma o pedir revisión humana con escalate."));
    }

    /** {@code UNRESOLVED_TYPE}: falla cerrado (D-002). */
    public RejectedException asRejection() {
        return new RejectedException(evidenced(Rejection.of(RuleId.UNRESOLVED_TYPE,
                        "No se pudo resolver '" + expression + "' al analizar " + measuredClass
                                + "; sin tipos resueltos no se pueden verificar las reglas ni calcular las métricas."))
                .requiring("Declarar o corregir el tipo que falta con las operaciones del protocolo.")
                .notValid("usar tipos que no existen en el dominio ni en el JDK"));
    }

    /**
     * {@code UNRESOLVED_TYPE} cuando javac compila el resultado: el código es Java válido y el que no
     * puede es el analizador del servidor. Sigue fallando cerrado, pero lo dice y sugiere escalar.
     */
    public Rejection asAnalyzerLimit() {
        return evidenced(Rejection.of(RuleId.UNRESOLVED_TYPE,
                        "El resultado compila con javac, pero el analizador del servidor no pudo resolver '"
                                + expression + "' al analizar " + measuredClass
                                + ". Es un límite del analizador, no un error del código; sin tipos resueltos el"
                                + " servidor no puede verificar las reglas y no escribe (falla cerrado)."))
                .withSubcode("ANALYZER_LIMIT")
                .requiring("Escribir la expresión de otra forma equivalente o pedir revisión humana con escalate,"
                        + " citando esta expresión.")
                .notValid("reintentar la misma operación sin cambios", "esconder la expresión en otra clase");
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

    static String firstLine(Node node) {
        String text = node.toString();
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end) + " ...";
    }

    private Rejection evidenced(Rejection rejection) {
        return rejection.withEvidence(Map.of("class", measuredClass, "line", line, "expression", expression));
    }
}
