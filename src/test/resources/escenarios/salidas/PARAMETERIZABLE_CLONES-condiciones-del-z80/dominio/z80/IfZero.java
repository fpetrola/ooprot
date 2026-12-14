package com.empresa.proyecto.domain.z80;

/**
 * Holds when the last result was zero (Z).
 */
public final class IfZero implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matchesZero(true);
    }
}
