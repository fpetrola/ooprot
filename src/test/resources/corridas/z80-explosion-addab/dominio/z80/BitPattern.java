package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class BitPattern {

    private final int mask;

    private final int expected;

    public BitPattern(int mask, int expected) {
        if (!((expected & mask) == expected)) {
            throw new IllegalArgumentException("BitPattern: no se cumple (expected & mask) == expected");
        }
        this.mask = mask;
        this.expected = expected;
    }

    public boolean matches(Octet opcode) {
        return opcode.fitsMask(mask, expected);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof BitPattern comparado && Objects.equals(this.mask, comparado.mask) && Objects.equals(this.expected, comparado.expected);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.mask, this.expected);
    }
}
