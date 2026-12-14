package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class Octet {

    public static final Octet ZERO = new Octet(0);

    private final int value;

    public Octet(int value) {
        if (!(value >= 0 && value <= 0xFF)) {
            throw new IllegalArgumentException("Octet: no se cumple value >= 0 && value <= 0xFF");
        }
        this.value = value;
    }

    public Octet add(Octet other) {
        return new Octet((value + other.value) & 0xFF);
    }

    public Address asLowByteOf(Octet high) {
        return new Address((high.value << 8) | value);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Octet comparado && Objects.equals(this.value, comparado.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.value);
    }

    public void executeAsOpcodeOn(Z80 cpu) {
        new InstructionSet().execute(this, cpu);
    }

    public boolean carriesWhenAdding(Octet other) {
        return value + other.value > 0xFF;
    }

    public boolean fitsMask(int mask, int expected) {
        return (value & mask) == expected;
    }

    public Register registerAt(int shift) {
        return new Register((value >> shift) & 7);
    }

    public FlagCondition conditionAt(int shift) {
        return new FlagCondition(new Flag(((value >> (shift + 1)) & 1) + 1), ((value >> shift) & 1) == 1);
    }
}
