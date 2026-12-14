package com.empresa.proyecto.domain;

/**
 * Incrementa el registro B.
 */
public final class IncrementoB implements Instruccion {

    @Override
    public void ejecutarEn(Cpu cpu) {
        cpu.incrementarB();
    }
}
