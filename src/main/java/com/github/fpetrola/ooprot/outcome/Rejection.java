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

    private static final String ERROR = "error";

    private final RuleId rule;
    private final String severity;
    private final String subcode;
    private final List<Map<String, Object>> evidence;
    private final String reason;
    private final String required;
    private final List<String> notValid;

    private Rejection(RuleId rule, String severity, String subcode, List<Map<String, Object>> evidence, String reason,
            String required, List<String> notValid) {
        this.rule = rule;
        this.severity = severity;
        this.subcode = subcode;
        this.evidence = List.copyOf(evidence);
        this.reason = reason;
        this.required = required;
        this.notValid = List.copyOf(notValid);
    }

    public static Rejection of(RuleId rule, String reason) {
        return new Rejection(rule, ERROR, "", List.of(), reason, "", List.of());
    }

    public Rejection withSubcode(String newSubcode) {
        return new Rejection(rule, severity, newSubcode, evidence, reason, required, notValid);
    }

    /**
     * La misma violación con otra severidad ({@code warning}, {@code human_review}): viaja en
     * {@code violations[]} pero no puede ser la principal de un rechazo.
     */
    public Rejection withSeverity(String newSeverity) {
        return new Rejection(rule, newSeverity, subcode, evidence, reason, required, notValid);
    }

    /** Si es de severidad {@code error} (la que bloquea). */
    boolean isError() {
        return ERROR.equals(severity);
    }

    /** Agrega un elemento de evidencia (clase, miembro, línea, datos del AST...). */
    public Rejection withEvidence(Map<String, Object> item) {
        List<Map<String, Object>> extended = new ArrayList<>(evidence);
        extended.add(Collections.unmodifiableMap(new LinkedHashMap<>(item)));
        return new Rejection(rule, severity, subcode, extended, reason, required, notValid);
    }

    /** Qué hacer, expresado como operaciones del protocolo. */
    public Rejection requiring(String whatToDo) {
        return new Rejection(rule, severity, subcode, evidence, reason, whatToDo, notValid);
    }

    /** Atajos que no sirven para salir del rechazo. */
    public Rejection notValid(String... shortcuts) {
        List<String> extended = new ArrayList<>(notValid);
        extended.addAll(Arrays.asList(shortcuts));
        return new Rejection(rule, severity, subcode, evidence, reason, required, extended);
    }

    /** Escribe los campos de la violación principal de un rechazo. */
    void describeAsPrimaryOn(Map<String, Object> response) {
        response.put("rule", rule.toString());
        response.put("evidence", evidence);
        response.put("reason", reason);
        response.put("required", required);
        response.put("not_valid", notValid);
    }

    /** La violación como elemento de {@code violations[]}. */
    Map<String, Object> asViolation() {
        Map<String, Object> violation = new LinkedHashMap<>();
        violation.put("rule", rule.toString());
        violation.put("subcode", subcode);
        violation.put("severity", severity);
        violation.put("evidence", evidence);
        violation.put("reason", reason);
        violation.put("required", required);
        violation.put("not_valid", notValid);
        return Collections.unmodifiableMap(violation);
    }

    @Override
    public String toString() {
        return rule + (subcode.isEmpty() ? "" : "/" + subcode) + ": " + reason;
    }
}
