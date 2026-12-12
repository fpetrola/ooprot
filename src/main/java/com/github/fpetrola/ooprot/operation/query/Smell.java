package com.github.fpetrola.ooprot.operation.query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * Un hallazgo de {@code smells}: la regla que lo detecta, subcódigo, miembro afectado, evidencia,
 * motivo y la sugerencia de refactoring ({@code refactoring}, {@code target}, {@code hint}).
 * Inmutable: cada {@code with...} devuelve otro. Las reglas de la Fase 3 en adelante producen sus
 * hallazgos con esta forma a través de un {@link SmellDetector} (D-041).
 */
public final class Smell {

    private final RuleId rule;
    private final String subcode;
    private final String member;
    private final List<Map<String, Object>> evidence;
    private final String reason;
    private final Map<String, Object> suggestion;

    private Smell(RuleId rule, String subcode, String member, List<Map<String, Object>> evidence, String reason,
            Map<String, Object> suggestion) {
        this.rule = rule;
        this.subcode = subcode;
        this.member = member;
        this.evidence = List.copyOf(evidence);
        this.reason = reason;
        this.suggestion = suggestion;
    }

    public static Smell of(RuleId rule, String reason) {
        return new Smell(rule, "", "", List.of(), reason, suggestionOf("", "", ""));
    }

    public Smell withSubcode(String newSubcode) {
        return new Smell(rule, newSubcode, member, evidence, reason, suggestion);
    }

    /** El miembro afectado ({@code selector/aridad}, un campo) o vacío si es la clase entera. */
    public Smell inMember(String affected) {
        return new Smell(rule, subcode, affected, evidence, reason, suggestion);
    }

    public Smell withEvidence(Map<String, Object> item) {
        List<Map<String, Object>> extended = new ArrayList<>(evidence);
        extended.add(Collections.unmodifiableMap(new LinkedHashMap<>(item)));
        return new Smell(rule, subcode, member, extended, reason, suggestion);
    }

    /** El refactoring que lo resuelve (una operación del protocolo), sobre qué y cómo. */
    public Smell suggesting(String refactoring, String target, String hint) {
        return new Smell(rule, subcode, member, evidence, reason, suggestionOf(refactoring, target, hint));
    }

    /** {@code {"smell", "subcode", "member", "evidence", "reason", "suggestion": {refactoring, target, hint}}}. */
    Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("smell", rule.toString());
        json.put("subcode", subcode);
        json.put("member", member);
        json.put("evidence", evidence);
        json.put("reason", reason);
        json.put("suggestion", suggestion);
        return Collections.unmodifiableMap(json);
    }

    private static Map<String, Object> suggestionOf(String refactoring, String target, String hint) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("refactoring", refactoring);
        json.put("target", target);
        json.put("hint", hint);
        return Collections.unmodifiableMap(json);
    }

    @Override
    public String toString() {
        return rule + (subcode.isEmpty() ? "" : "/" + subcode) + (member.isEmpty() ? "" : " en " + member) + ": " + reason;
    }
}
