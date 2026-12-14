package com.empresa.proyecto.domain;

/**
 * Decide si un salto se toma.
 */
public interface Condition {

    boolean holdsFor(Flags flags);
}
