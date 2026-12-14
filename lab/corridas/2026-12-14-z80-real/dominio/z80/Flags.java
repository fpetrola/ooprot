package com.empresa.proyecto.domain.z80;

import java.util.Objects;

public final class Flags {

    public static final Flags CLEAR = new Flags(false, false);

    private final boolean zero;

    private final boolean carry;

    public Flags(boolean zero, boolean carry) {
        this.zero = zero;
        this.carry = carry;
    }

    public Flags keepCarryWithZeroOf(Octet result) {
        return new Flags(result.equals(Octet.ZERO), carry);
    }

    public boolean matchesZero(boolean wanted) {
        return zero == wanted;
    }

    public boolean matchesCarry(boolean wanted) {
        return carry == wanted;
    }

    public static Flags after(Octet result, boolean carry) {
        return new Flags(result.equals(Octet.ZERO), carry);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Flags comparado && Objects.equals(this.zero, comparado.zero) && Objects.equals(this.carry, comparado.carry);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.zero, this.carry);
    }
}
