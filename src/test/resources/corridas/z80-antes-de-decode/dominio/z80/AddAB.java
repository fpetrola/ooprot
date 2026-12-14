package com.empresa.proyecto.domain.z80;

/**
 * Adds register B into register A (ADD A,B).
 */
public final class AddAB implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.addBToA();
    }
}
