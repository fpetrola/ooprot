package com.github.fpetrola.ooprot.model;

/**
 * El nombre de un campo o de un parámetro ({@code precios}, {@code libro}): un identificador Java que
 * empieza con minúscula y no es palabra reservada.
 */
public final class VariableName {

    private final JavaIdentifier identifier;

    public VariableName(String name) {
        this.identifier = new JavaIdentifier(name, "El nombre de variable");
        if (identifier.startsWithUpperCase() || !Character.isLetter(name.codePointAt(0))) {
            throw new IllegalArgumentException("El nombre de variable debe empezar con una letra minúscula: '" + name + "'");
        }
    }

    /** El nombre que corresponde a un parámetro de ese tipo cuando el agente solo da el tipo ({@code Libro} → {@code libro}). */
    public static VariableName forType(TypeName type) {
        String simple = type.toString().replaceAll("<.*", "").replaceAll("\\[\\]", "s");
        simple = simple.substring(simple.lastIndexOf('.') + 1);
        return new VariableName(Character.toLowerCase(simple.charAt(0)) + simple.substring(1));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VariableName that && identifier.equals(that.identifier);
    }

    @Override
    public int hashCode() {
        return identifier.hashCode();
    }

    @Override
    public String toString() {
        return identifier.toString();
    }
}
