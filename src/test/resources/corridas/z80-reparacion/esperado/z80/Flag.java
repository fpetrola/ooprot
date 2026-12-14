package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class Flag {

    public static final Flag ZERO = new Flag(1);

    public static final Flag CARRY = new Flag(2);

    private final int mask;

    public Flag(int mask) {
        if (!(mask == 1 || mask == 2)) {
            throw new IllegalArgumentException("Flag: no se cumple mask == 1 || mask == 2");
        }
        this.mask = mask;
    }

    public boolean appearsIn(int bits) {
        return (bits & mask) != 0;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Flag comparado && Objects.equals(this.mask, comparado.mask);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.mask);
    }
}
