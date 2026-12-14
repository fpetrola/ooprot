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

    public Instruction decode() {
        return switch(value) {
            case 0x00 ->
                new Nop();
            case 0x06 ->
                new LoadBImmediate();
            case 0x3E ->
                new LoadAImmediate();
            case 0x80 ->
                new AddAB();
            case 0xC3 ->
                new JumpAbsolute();
            case 0x32 ->
                new StoreAAbsolute();
            case 0x76 ->
                new Halt();
            default ->
                throw new IllegalStateException("Unsupported opcode: " + value);
        };
    }

    public void executeAsOpcodeOn(Z80 cpu) {
        decode().executeOn(cpu);
    }

    public Octet subtract(Octet other) {
        return new Octet((value - other.value) & 0xFF);
    }

    public boolean carriesWhenAdding(Octet other) {
        return value + other.value > 0xFF;
    }

    public boolean borrowsWhenSubtracting(Octet other) {
        return value < other.value;
    }

    public Octet decrement() {
        return new Octet((value - 1) & 0xFF);
    }
}
