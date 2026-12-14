package com.empresa.proyecto.domain.z80;

/**
 * Adds register C into register A (ADD A,C).
 */
public final class AddAC implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.add(Register.C, Register.A);
    }
}
