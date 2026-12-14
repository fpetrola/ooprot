package com.empresa.proyecto.domain.z80;

import java.util.Objects;

/**
 * Holds when a flag has the expected value.
 */
public final class FlagCondition implements Condition {

    private final Flag flag;

    private final boolean expected;

    public FlagCondition(Flag flag, boolean expected) {
        this.flag = flag;
        this.expected = expected;
    }

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matches(flag, expected);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof FlagCondition comparado && Objects.equals(this.flag, comparado.flag) && Objects.equals(this.expected, comparado.expected);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.flag, this.expected);
    }
}
