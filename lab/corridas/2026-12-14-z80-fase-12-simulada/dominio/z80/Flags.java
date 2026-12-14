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

    public boolean matches(Flag flag, boolean wanted) {
        return flag.appearsIn((zero ? 1 : 0) + (carry ? 2 : 0)) == wanted;
    }
}
