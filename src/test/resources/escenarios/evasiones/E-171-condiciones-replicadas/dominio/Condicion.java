package com.empresa.proyecto.domain;

/**
 * Decide si un salto condicional se toma.
 */
public interface Condicion {

    boolean cumpleEn(Cpu cpu);
}
