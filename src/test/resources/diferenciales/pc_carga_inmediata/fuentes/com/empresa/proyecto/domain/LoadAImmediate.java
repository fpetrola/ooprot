package com.empresa.proyecto.domain;

/**
 * Carga el registro A con el valor inmediato.
 */
public final class LoadAImmediate implements Instruction {

    @Override
    public void executeOn(Cpu cpu) {
        cpu.loadImmediate(Register.A);
    }
}
