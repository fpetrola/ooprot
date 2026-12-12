package com.github.fpetrola.ooprot.outcome;

/**
 * Qué tan fuerte es una violación (mcp1.md, "Validación"): un error bloquea la operación; una
 * advertencia o un pedido de revisión humana no bloquean y viajan como señales.
 */
public enum Severity {
    ERROR("error"),
    WARNING("warning"),
    HUMAN_REVIEW("human_review");

    private final String json;

    Severity(String json) {
        this.json = json;
    }

    /** Si una violación con esta severidad impide aplicar la operación. */
    public boolean blocks() {
        return this == ERROR;
    }

    @Override
    public String toString() {
        return json;
    }
}
