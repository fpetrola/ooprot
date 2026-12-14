package com.empresa.proyecto.domain;

/**
 * Ejecuta un paso del programa.
 */
public interface Instruction {

    void executeOn(Cpu cpu);
}
