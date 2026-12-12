package com.github.fpetrola.ooprot.model;

/** El nombre de un mensaje ({@code precioDe}): un identificador Java que no es palabra reservada. */
public final class Selector {

    private final JavaIdentifier identifier;

    public Selector(String name) {
        this.identifier = new JavaIdentifier(name, "El selector");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Selector that && identifier.equals(that.identifier);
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
