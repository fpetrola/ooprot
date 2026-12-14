package com.empresa.proyecto.domain;

import java.util.Objects;

/**
 * Guarda las banderas del procesador.
 */
public final class Flags {

    private final boolean zero;
    private final boolean carry;

    public Flags(boolean zero, boolean carry) {
        this.zero = zero;
        this.carry = carry;
    }

    public boolean matches(Flag flag, boolean wanted) {
        return flag.readFrom(zero, carry) == wanted;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Flags otras && zero == otras.zero && carry == otras.carry;
    }

    @Override
    public int hashCode() {
        return Objects.hash(zero, carry);
    }
}
