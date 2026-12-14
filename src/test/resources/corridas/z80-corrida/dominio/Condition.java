package com.empresa.proyecto.domain.z80;

/**
 * Tells whether a conditional instruction takes effect.
 */
public interface Condition {

    boolean holdsFor(Flags flags);
}
