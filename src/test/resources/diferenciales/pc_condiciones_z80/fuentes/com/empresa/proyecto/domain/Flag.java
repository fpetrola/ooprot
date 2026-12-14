package com.empresa.proyecto.domain;

import java.util.Objects;

/**
 * Nombra una bandera del procesador.
 */
public final class Flag {

    public static final Flag ZERO = new Flag(0);
    public static final Flag CARRY = new Flag(1);

    private final int bit;

    public Flag(int bit) {
        this.bit = bit;
    }

    public boolean readFrom(boolean zero, boolean carry) {
        return bit == 0 ? zero : carry;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Flag otra && bit == otra.bit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bit);
    }
}
