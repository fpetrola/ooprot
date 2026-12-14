package com.empresa.proyecto.domain;

/**
 * Aplica el efecto de un código de operación sobre la CPU.
 */
public interface Instruccion {

    void ejecutarEn(Cpu cpu);
}
