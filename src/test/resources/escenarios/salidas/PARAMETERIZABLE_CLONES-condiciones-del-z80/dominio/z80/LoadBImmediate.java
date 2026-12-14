package com.empresa.proyecto.domain.z80;

/**
 * Loads the next byte into register B (LD B,n).
 */
public final class LoadBImmediate implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.loadBImmediate();
    }
}
