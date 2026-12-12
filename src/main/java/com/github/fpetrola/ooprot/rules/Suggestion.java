package com.github.fpetrola.ooprot.rules;

/**
 * La sugerencia de refactoring de una violación (para {@code smells}): la operación del protocolo que la
 * resuelve, sobre qué tipo y cómo. Sin sugerencia, los tres textos van vacíos.
 */
record Suggestion(String refactoring, String target, String hint) {

    static final Suggestion NONE = new Suggestion("", "", "");
}
