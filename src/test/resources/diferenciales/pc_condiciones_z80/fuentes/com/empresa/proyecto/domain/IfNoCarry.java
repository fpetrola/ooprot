package com.empresa.proyecto.domain;

/**
 * Se cumple sin la bandera de acarreo.
 */
public final class IfNoCarry implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matches(Flag.CARRY, false);
    }
}
