package com.empresa.proyecto.domain.z80;

/**
 * Subtracts register B from register A (SUB B).
 */
public final class SubtractB implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.subtractBFromA();
    }
}
