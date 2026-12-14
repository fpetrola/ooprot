package com.empresa.proyecto.domain.z80;

/**
 * Holds when the last operation carried (C).
 */
public final class IfCarry implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matchesCarry(true);
    }
}
