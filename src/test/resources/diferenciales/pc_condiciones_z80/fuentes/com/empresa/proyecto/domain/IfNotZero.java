package com.empresa.proyecto.domain;

/**
 * Se cumple sin la bandera de cero.
 */
public final class IfNotZero implements Condition {

    @Override
    public boolean holdsFor(Flags flags) {
        return flags.matches(Flag.ZERO, false);
    }
}
