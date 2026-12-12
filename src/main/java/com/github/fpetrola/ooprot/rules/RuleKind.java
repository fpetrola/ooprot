package com.github.fpetrola.ooprot.rules;

/**
 * Si una regla decide con evidencia verificable del AST y los tipos (determinística) o con una señal
 * que puede tener falsos positivos (heurística, basada en métricas). mcp1.md pide informarlo por regla.
 */
public enum RuleKind {
    DETERMINISTIC("deterministic"),
    HEURISTIC("heuristic");

    private final String json;

    RuleKind(String json) {
        this.json = json;
    }

    @Override
    public String toString() {
        return json;
    }
}
