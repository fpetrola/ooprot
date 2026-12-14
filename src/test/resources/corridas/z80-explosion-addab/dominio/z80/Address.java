package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class Address {

    public static final Address START = new Address(0);

    private final int value;

    public Address(int value) {
        if (!(value >= 0 && value <= 0xFFFF)) {
            throw new IllegalArgumentException("Address: no se cumple value >= 0 && value <= 0xFFFF");
        }
        this.value = value;
    }

    public Address next() {
        return new Address((value + 1) & 0xFFFF);
    }

    public int indexInto(int cells) {
        return value % cells;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Address comparado && Objects.equals(this.value, comparado.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.value);
    }
}
