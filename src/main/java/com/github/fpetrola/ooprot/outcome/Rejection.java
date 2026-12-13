package com.github.fpetrola.ooprot.outcome;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Una violación que impide aplicar una operación: regla, subcódigo, evidencia, motivo, qué hacer
 * ({@code required}) y qué atajos no sirven ({@code not_valid}). Inmutable: cada {@code with...}
 * devuelve otra. Las reglas de diseño (Fase 3) usan la misma forma con su propio id y severidad.
 */
public final class Rejection {

    private final RuleId rule;
    private final Severity severity;
    private final String subcode;
    private final List<Map<String, Object>> evidence;
    private final String reason;
    private final String required;
    private final List<String> notValid;
    private final boolean preexisting;

    private Rejection(RuleId rule, Severity severity, String subcode, List<Map<String, Object>> evidence, String reason,
            String required, List<String> notValid) {
        this(rule, severity, subcode, evidence, reason, required, notValid, false);
    }

    private Rejection(RuleId rule, Severity severity, String subcode, List<Map<String, Object>> evidence, String reason,
            String required, List<String> notValid, boolean preexisting) {
        this.rule = rule;
        this.severity = severity;
        this.subcode = subcode;
        this.evidence = List.copyOf(evidence);
        this.reason = reason;
        this.required = required;
        this.notValid = List.copyOf(notValid);
        this.preexisting = preexisting;
    }

    public static Rejection of(RuleId rule, String reason) {
        return new Rejection(rule, Severity.ERROR, "", List.of(), reason, "", List.of());
    }

    public Rejection withSubcode(String newSubcode) {
        return new Rejection(rule, severity, newSubcode, evidence, reason, required, notValid, preexisting);
    }

    /**
     * La misma violación con otra severidad ({@code warning}, {@code human_review}): viaja en
     * {@code violations[]} pero no puede ser la principal de un rechazo.
     */
    public Rejection withSeverity(Severity newSeverity) {
        return new Rejection(rule, newSeverity, subcode, evidence, reason, required, notValid, preexisting);
    }

    /** Si es de severidad {@code error} (la que bloquea). */
    boolean isError() {
        return severity.blocks();
    }

    /** Agrega un elemento de evidencia (clase, miembro, línea, datos del AST...). */
    public Rejection withEvidence(Map<String, Object> item) {
        List<Map<String, Object>> extended = new ArrayList<>(evidence);
        extended.add(Collections.unmodifiableMap(new LinkedHashMap<>(item)));
        return new Rejection(rule, severity, subcode, extended, reason, required, notValid, preexisting);
    }

    /** Qué hacer, expresado como operaciones del protocolo. */
    public Rejection requiring(String whatToDo) {
        return new Rejection(rule, severity, subcode, evidence, reason, whatToDo, notValid, preexisting);
    }

    /** Atajos que no sirven para salir del rechazo. */
    public Rejection notValid(String... shortcuts) {
        List<String> extended = new ArrayList<>(notValid);
        extended.addAll(Arrays.asList(shortcuts));
        return new Rejection(rule, severity, subcode, evidence, reason, required, extended, preexisting);
    }

    /**
     * La misma violación marcada como deuda anterior a la escritura (D-074): viaja como propiedad del hallazgo,
     * {@code preexisting: true}, no como un elemento más de la evidencia.
     */
    public Rejection asPreexisting() {
        return new Rejection(rule, severity, subcode, evidence, reason, required, notValid, true);
    }

    /** Escribe los campos de la violación principal de un rechazo. */
    void describeAsPrimaryOn(Map<String, Object> response) {
        response.put("rule", rule.toString());
        response.put("evidence", evidence);
        response.put("reason", reason);
        response.put("required", required);
        response.put("not_valid", notValid);
        if (preexisting) {
            response.put("preexisting", true);
        }
    }

    /** La violación como elemento de {@code violations[]}. */
    Map<String, Object> asViolation() {
        Map<String, Object> violation = new LinkedHashMap<>();
        violation.put("rule", rule.toString());
        violation.put("subcode", subcode);
        violation.put("severity", severity.toString());
        violation.put("evidence", evidence);
        violation.put("reason", reason);
        violation.put("required", required);
        violation.put("not_valid", notValid);
        if (preexisting) {
            violation.put("preexisting", true);
        }
        return Collections.unmodifiableMap(violation);
    }

    @Override
    public String toString() {
        return rule + (subcode.isEmpty() ? "" : "/" + subcode) + ": " + reason;
    }
}
