package com.empresa.proyecto.domain.z80;

/**
 * Holds when the last operation did not carry (NC).
 */
public final class IfNoCarry implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matchesCarry(false);
    }
}
