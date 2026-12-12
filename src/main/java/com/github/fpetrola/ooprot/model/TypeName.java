package com.github.fpetrola.ooprot.model;

/**
 * Un tipo Java tal como se escribe en el código ({@code Map<Libro, Dinero>}), en su forma
 * canónica impresa. Lo produce el parser de fragmentos; dos escrituras equivalentes son iguales.
 */
public final class TypeName {

    private final String canonicalText;

    public TypeName(String canonicalText) {
        this.canonicalText = canonicalText;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TypeName that && canonicalText.equals(that.canonicalText);
    }

    @Override
    public int hashCode() {
        return canonicalText.hashCode();
    }

    @Override
    public String toString() {
        return canonicalText;
    }
}
