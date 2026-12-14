package com.empresa.proyecto.domain.z80;

/**
 * Holds when the last result was not zero (NZ).
 */
public final class IfNotZero implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matchesZero(false);
    }
}
