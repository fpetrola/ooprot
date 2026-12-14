package com.empresa.proyecto.domain;

/**
 * Se cumple con la bandera de cero.
 */
public final class IfZero implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matches(Flag.ZERO, true);
    }
}
