package com.empresa.proyecto.domain;

/**
 * Incrementa el registro A.
 */
public final class IncrementoA implements Instruccion {

    @Override
    public void ejecutarEn(Cpu cpu) {
        cpu.incrementarA();
    }
}
