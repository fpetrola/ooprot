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

    /** Los argumentos no tienen la forma pedida o no parsean como el fragmento de Java esperado. */
    public static final String INVALID_INPUT = "INVALID_INPUT";
    /** Una precondición propia de la operación no se cumple; el {@code subcode} dice cuál. */
    public static final String PRECONDITION_FAILED = "PRECONDITION_FAILED";
    /** La foto resultante no compila con javac. */
    public static final String COMPILE_FAILED = "COMPILE_FAILED";
    /** Un tipo que hace falta para decidir no se pudo resolver: se falla cerrado (D-002). */
    public static final String UNRESOLVED_TYPE = "UNRESOLVED_TYPE";

    private static final String ERROR = "error";

    private final String rule;
    private final String subcode;
    private final List<Map<String, Object>> evidence;
    private final String reason;
    private final String required;
    private final List<String> notValid;

    private Rejection(String rule, String subcode, List<Map<String, Object>> evidence, String reason,
            String required, List<String> notValid) {
        this.rule = rule;
        this.subcode = subcode;
        this.evidence = List.copyOf(evidence);
        this.reason = reason;
        this.required = required;
        this.notValid = List.copyOf(notValid);
    }

    public static Rejection of(String rule, String reason) {
        return new Rejection(rule, "", List.of(), reason, "", List.of());
    }

    public Rejection withSubcode(String newSubcode) {
        return new Rejection(rule, newSubcode, evidence, reason, required, notValid);
    }

    /** Agrega un elemento de evidencia (clase, miembro, línea, datos del AST...). */
    public Rejection withEvidence(Map<String, Object> item) {
        List<Map<String, Object>> extended = new ArrayList<>(evidence);
        extended.add(Collections.unmodifiableMap(new LinkedHashMap<>(item)));
        return new Rejection(rule, subcode, extended, reason, required, notValid);
    }

    /** Qué hacer, expresado como operaciones del protocolo. */
    public Rejection requiring(String whatToDo) {
        return new Rejection(rule, subcode, evidence, reason, whatToDo, notValid);
    }

    /** Atajos que no sirven para salir del rechazo. */
    public Rejection notValid(String... shortcuts) {
        List<String> extended = new ArrayList<>(notValid);
        extended.addAll(Arrays.asList(shortcuts));
        return new Rejection(rule, subcode, evidence, reason, required, extended);
    }

    /** Escribe los campos de la violación principal de un rechazo. */
    void describeAsPrimaryOn(Map<String, Object> response) {
        response.put("rule", rule);
        response.put("evidence", evidence);
        response.put("reason", reason);
        response.put("required", required);
        response.put("not_valid", notValid);
    }

    /** La violación como elemento de {@code violations[]}. */
    Map<String, Object> asViolation() {
        Map<String, Object> violation = new LinkedHashMap<>();
        violation.put("rule", rule);
        violation.put("subcode", subcode);
        violation.put("severity", ERROR);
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
