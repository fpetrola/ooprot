package com.github.fpetrola.ooprot.model;

/**
 * Nombre simple de una clase del dominio ({@code Carrito}): un identificador Java que empieza con
 * mayúscula, sin paquete. El paquete lo pone el workspace (D-024).
 */
public final class ClassName {

    private final JavaIdentifier identifier;

    public ClassName(String name) {
        this.identifier = new JavaIdentifier(name, "El nombre de clase");
        if (!identifier.startsWithUpperCase()) {
            throw new IllegalArgumentException("El nombre de clase debe empezar con mayúscula: '" + name + "'");
        }
    }

    public String qualifiedIn(String packageName) {
        return packageName.isEmpty() ? toString() : packageName + "." + this;
    }

    public String sourceFileName() {
        return this + ".java";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ClassName that && identifier.equals(that.identifier);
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
