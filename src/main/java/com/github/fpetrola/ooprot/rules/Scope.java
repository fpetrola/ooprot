package com.github.fpetrola.ooprot.rules;

/** Sobre qué se evalúa una regla: el código de un miembro, una clase o el dominio entero (plan, §5.2). */
public enum Scope {
    METHOD("method"),
    CLASS("class"),
    MODEL("model");

    private final String json;

    Scope(String json) {
        this.json = json;
    }

    @Override
    public String toString() {
        return json;
    }
}
