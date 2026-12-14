package com.empresa.proyecto.domain.z80;

/**
 * Adds register C into register A.
 */
public final class AddCToA implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.addCToA();
    }
}
