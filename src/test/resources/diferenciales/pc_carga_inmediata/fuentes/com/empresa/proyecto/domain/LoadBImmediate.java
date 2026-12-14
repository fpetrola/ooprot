package com.empresa.proyecto.domain;

/**
 * Carga el registro B con el valor inmediato.
 */
public final class LoadBImmediate implements Instruction {

    @Override
    public void executeOn(Cpu cpu) {
        cpu.loadImmediate(Register.B);
    }
}
