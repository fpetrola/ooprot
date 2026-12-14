package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class Register {

    public static final Register B = new Register(0);

    public static final Register C = new Register(1);

    public static final Register D = new Register(2);

    public static final Register E = new Register(3);

    public static final Register H = new Register(4);

    public static final Register L = new Register(5);

    public static final Register A = new Register(7);

    private final int encoding;

    public Register(int encoding) {
        if (!(encoding >= 0 && encoding <= 7 && encoding != 6)) {
            throw new IllegalArgumentException("Register: no se cumple encoding >= 0 && encoding <= 7 && encoding != 6");
        }
        this.encoding = encoding;
    }

    public int indexInto(int cells) {
        return encoding % cells;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Register comparado && Objects.equals(this.encoding, comparado.encoding);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.encoding);
    }
}
