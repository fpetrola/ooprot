package com.github.fpetrola.ooprot.outcome;

import java.util.regex.Pattern;

/**
 * Identificador de una regla del protocolo ({@code FEATURE_ENVY}, {@code INVALID_INPUT}): el que
 * viaja como {@code rule} en un rechazo y como {@code smell} en un hallazgo. Vive en {@code outcome}
 * porque todo rechazo lo lleva y {@code outcome} no depende de otros paquetes (D-035). Las reglas
 * "de sistema" (no de diseño) son constantes de esta clase.
 */
public final class RuleId {

    /** Declarado antes que las constantes: las inicializa. */
    private static final Pattern UPPER_SNAKE_CASE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");

    /** Los argumentos no tienen la forma pedida o no parsean como el fragmento de Java esperado. */
    public static final RuleId INVALID_INPUT = new RuleId("INVALID_INPUT");
    /** Una precondición propia de la operación no se cumple; el {@code subcode} dice cuál. */
    public static final RuleId PRECONDITION_FAILED = new RuleId("PRECONDITION_FAILED");
    /** La foto resultante no compila con javac. */
    public static final RuleId COMPILE_FAILED = new RuleId("COMPILE_FAILED");
    /** Un tipo que hace falta para decidir no se pudo resolver: se falla cerrado (D-002). */
    public static final RuleId UNRESOLVED_TYPE = new RuleId("UNRESOLVED_TYPE");
    /** La operación está declarada pero todavía no está disponible. */
    public static final RuleId NOT_AVAILABLE_IN_PHASE = new RuleId("NOT_AVAILABLE_IN_PHASE");
    /** Falla interna del servidor; nunca escribe (D-009). */
    public static final RuleId INTERNAL_ERROR = new RuleId("INTERNAL_ERROR");

    private final String name;

    public RuleId(String name) {
        if (!UPPER_SNAKE_CASE.matcher(name).matches()) {
            throw new IllegalArgumentException("Id de regla inválido (se espera MAYUSCULAS_CON_GUIONES): '" + name + "'");
        }
        this.name = name;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RuleId that && name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
