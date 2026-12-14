package com.empresa.proyecto.domain;

import java.util.Objects;

/**
 * Nombra un registro del procesador.
 */
public final class Register {

    public static final Register A = new Register(0);
    public static final Register B = new Register(1);

    private final int index;

    public Register(int index) {
        this.index = index;
    }

    public boolean isFirst() {
        return index == 0;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Register otro && index == otro.index;
    }

    @Override
    public int hashCode() {
        return Objects.hash(index);
    }
}
