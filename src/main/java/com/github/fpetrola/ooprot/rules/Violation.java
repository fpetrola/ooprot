package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * Un incumplimiento de una regla en una clase del dominio: regla, subcódigo, severidad, miembro,
 * evidencia del AST, motivo, qué hacer ({@code required}, en operaciones del protocolo), qué atajos no
 * sirven ({@code not_valid}) y la sugerencia de refactoring para {@code smells}. Inmutable: cada
 * {@code with...} devuelve otra. En una escritura se vuelve un {@link Rejection}; en {@code smells}, un
 * hallazgo (a través de {@link ViolationDescriber}, porque {@code rules} no conoce {@code operation}).
 */
public final class Violation {

    /** Las claves de la evidencia que ubican un hallazgo dentro de un miembro. */
    private static final List<String> LOCUS_KEYS = List.of("expression", "receiverType");

    private final RuleId rule;
    private final Severity severity;
    private final String qualifiedClass;
    private final String subcode;
    private final String member;
    private final List<Map<String, Object>> evidence;
    private final String reason;
    private final String required;
    private final List<String> notValid;
    private final Suggestion suggestion;
    private final boolean preexisting;
    private final String debtRequired;

    private Violation(RuleId rule, Severity severity, String qualifiedClass, String subcode, String member,
            List<Map<String, Object>> evidence, String reason, String required, List<String> notValid,
            Suggestion suggestion, boolean preexisting) {
        this(rule, severity, qualifiedClass, subcode, member, evidence, reason, required, notValid, suggestion,
                preexisting, "");
    }

    private Violation(RuleId rule, Severity severity, String qualifiedClass, String subcode, String member,
            List<Map<String, Object>> evidence, String reason, String required, List<String> notValid,
            Suggestion suggestion, boolean preexisting, String debtRequired) {
        this.debtRequired = debtRequired;
        this.rule = rule;
        this.severity = severity;
        this.qualifiedClass = qualifiedClass;
        this.subcode = subcode;
        this.member = member;
        this.evidence = List.copyOf(evidence);
        this.reason = reason;
        this.required = required;
        this.notValid = List.copyOf(notValid);
        this.suggestion = suggestion;
        this.preexisting = preexisting;
    }

    static Violation of(RuleId rule, Severity severity, String qualifiedClass, String reason) {
        return new Violation(rule, severity, qualifiedClass, "", "", List.of(), reason, "", List.of(), Suggestion.NONE,
                false);
    }

    public Violation withSubcode(String newSubcode) {
        return new Violation(rule, severity, qualifiedClass, newSubcode, member, evidence, reason, required, notValid,
                suggestion, preexisting, debtRequired);
    }

    /** El miembro afectado ({@code selector/aridad}, un campo) o vacío si es la clase entera. */
    public Violation inMember(String affected) {
        return new Violation(rule, severity, qualifiedClass, subcode, affected, evidence, reason, required, notValid,
                suggestion, preexisting, debtRequired);
    }

    /** Agrega un elemento de evidencia (clase, miembro, línea, datos del AST...). */
    public Violation withEvidence(Map<String, Object> item) {
        List<Map<String, Object>> extended = new ArrayList<>(evidence);
        extended.add(Collections.unmodifiableMap(new LinkedHashMap<>(item)));
        return new Violation(rule, severity, qualifiedClass, subcode, member, extended, reason, required, notValid,
                suggestion, preexisting, debtRequired);
    }

    /** Qué hacer, expresado como operaciones del protocolo. */
    public Violation requiring(String whatToDo) {
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason, whatToDo, notValid,
                suggestion, preexisting, debtRequired);
    }

    /**
     * Qué hacer cuando la violación es deuda anterior a la escritura ({@link #asPreexistingDebt()}), si es distinto de
     * lo que se pide a una clase nueva: por ejemplo, {@code TYPE_CODE} pide el State manual a una clase nueva y
     * {@code replaceTypeCodeWithState} a un código de tipo que ya está en el dominio (9b.5, D-115).
     */
    public Violation requiringWhenPreexisting(String whatToDo) {
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason, required, notValid,
                suggestion, preexisting, whatToDo);
    }

    /** Atajos que no sirven para salir de la violación. */
    public Violation notValid(String... shortcuts) {
        List<String> extended = new ArrayList<>(notValid);
        extended.addAll(Arrays.asList(shortcuts));
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason, required, extended,
                suggestion, preexisting, debtRequired);
    }

    /** El refactoring que la resuelve (una operación del protocolo), sobre qué y cómo; lo muestra {@code smells}. */
    public Violation suggesting(String refactoring, String target, String hint) {
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason, required, notValid,
                new Suggestion(refactoring, target, hint), preexisting, debtRequired);
    }

    /**
     * La misma violación marcada como deuda anterior a la escritura en una clase que la escritura toca:
     * sigue bloqueando (tocar obliga a dejarla bien, D-051), con {@code preexisting: true} como propiedad del
     * hallazgo (no en la evidencia) y {@code escalate} como salida en {@code required} si no se puede saldar con
     * las operaciones del protocolo (D-074).
     */
    public Violation asPreexistingDebt() {
        String base = debtRequired.isEmpty() ? required : debtRequired;
        String withEscalation = base + (base.isEmpty() ? "" : " ")
                + "La deuda es anterior a esta escritura: si no se puede saldar con las operaciones del protocolo, pedir"
                + " revisión humana con escalate.";
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason, withEscalation, notValid,
                suggestion, true, debtRequired);
    }

    /** La misma violación con otra severidad: una advertencia o una revisión humana no bloquean. */
    public Violation withSeverity(Severity newSeverity) {
        return new Violation(rule, newSeverity, qualifiedClass, subcode, member, evidence, reason, required, notValid,
                suggestion, preexisting, debtRequired);
    }

    /**
     * Deuda anterior de uno de los hallazgos dados ({@code REGLA/SUBCÓDIGO}) pasa a advertencia: no bloquea y viaja como
     * señal, con su {@code required} (D-118). Lo que no es deuda anterior no cambia.
     */
    public Violation toleratedIf(Set<String> findings) {
        return preexisting && findings.contains(rule + "/" + subcode) ? withSeverity(Severity.WARNING) : this;
    }

    /**
     * Uno de los hallazgos dados, anterior o nuevo, pasa a advertencia (D-140). Un hallazgo se nombra
     * {@code REGLA/SUBCÓDIGO} o, acotado a un rol, {@code REGLA/SUBCÓDIGO@role=Rol}: entonces solo si la evidencia
     * nombra ese rol (D-146: la rama sobre la bandera del rol de estado generado, no la de cualquier rol).
     */
    public Violation toleratedAlwaysIf(Set<String> findings) {
        String finding = rule + "/" + subcode;
        boolean named = findings.contains(finding) || evidence.stream().filter(item -> item.containsKey("role"))
                .anyMatch(item -> findings.contains(finding + "@role=" + item.get("role")));
        return named && blocks() ? withSeverity(Severity.WARNING) : this;
    }

    /** Si es el mismo hallazgo de clase que otra en otro tipo: misma regla, subcódigo y miembro (para agruparlas). */
    boolean sameMemberFindingAs(Violation other) {
        return rule.equals(other.rule) && subcode.equals(other.subcode) && member.equals(other.member);
    }

    /** El miembro donde está, como lo nombran las reglas ({@code selector/aridad}); vacío si es de la clase. */
    String member() {
        return member;
    }

    /** La clase sobre la que es (nombre calificado). */
    String qualifiedClass() {
        return qualifiedClass;
    }

    /** {@code REGLA/SUBCÓDIGO}. */
    String finding() {
        return rule + "/" + subcode;
    }

    /**
     * La misma violación como representante de otras iguales en otras clases ({@code signals[]} agrupado): el motivo y
     * la evidencia nombran todas las clases.
     */
    Violation representing(List<Violation> others) {
        List<String> classes = new ArrayList<>(List.of(qualifiedClass));
        others.forEach(other -> classes.add(other.qualifiedClass));
        List<String> simple = classes.stream().map(name -> name.substring(name.lastIndexOf('.') + 1)).toList();
        return new Violation(rule, severity, qualifiedClass, subcode, member, evidence, reason + " Lo mismo en "
                + String.join(", ", simple.subList(1, simple.size())) + ".", required, notValid, suggestion,
                preexisting, debtRequired).withEvidence(Map.of("classes", classes));
    }

    /** Si impide aplicar la operación. */
    public boolean blocks() {
        return severity.blocks();
    }

    /**
     * Si es el mismo hallazgo que otra: la misma regla, subcódigo, clase y miembro, y dentro del miembro la
     * misma expresión y el mismo tipo de receptor (la línea no cuenta: se corre cuando se edita arriba).
     */
    public boolean sameFindingAs(Violation other) {
        return rule.equals(other.rule) && subcode.equals(other.subcode) && qualifiedClass.equals(other.qualifiedClass)
                && member.equals(other.member) && locus().equals(other.locus());
    }

    private List<Object> locus() {
        List<Object> locus = new ArrayList<>();
        for (Map<String, Object> item : evidence) {
            for (String key : LOCUS_KEYS) {
                if (item.containsKey(key)) {
                    locus.add(key + "=" + item.get(key));
                }
            }
        }
        return locus;
    }

    /** Si es sobre la clase dada (nombre calificado). */
    public boolean concerns(String candidateClass) {
        return qualifiedClass.equals(candidateClass);
    }

    /** La violación como rechazo de una escritura. */
    public Rejection asRejection() {
        Rejection rejection = Rejection.of(rule, reason).withSeverity(severity).withSubcode(subcode)
                .requiring(required)
                .notValid(notValid.toArray(String[]::new));
        for (Map<String, Object> item : evidence) {
            rejection = rejection.withEvidence(item);
        }
        return preexisting ? rejection.asPreexisting() : rejection;
    }

    public <T> T describeOn(ViolationDescriber<T> describer) {
        return describer.describe(rule, subcode, member, evidence, reason, suggestion.refactoring(), suggestion.target(),
                suggestion.hint());
    }

    @Override
    public String toString() {
        return rule + (subcode.isEmpty() ? "" : "/" + subcode) + " en " + qualifiedClass
                + (member.isEmpty() ? "" : "#" + member) + ": " + reason;
    }
}
