package com.empresa.proyecto.domain;

/**
 * Ejecuta un paso del programa sobre la CPU.
 */
public interface Instruccion {

    void ejecutarEn(Cpu cpu);
}
