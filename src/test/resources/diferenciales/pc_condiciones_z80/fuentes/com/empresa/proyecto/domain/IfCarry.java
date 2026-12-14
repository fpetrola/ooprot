package com.empresa.proyecto.domain;

/**
 * Se cumple con la bandera de acarreo.
 */
public final class IfCarry implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matches(Flag.CARRY, true);
    }
}
