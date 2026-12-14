package com.empresa.proyecto.domain.z80;

/**
 * Loads the next byte into register A (LD A,n).
 */
public final class LoadAImmediate implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.loadAImmediate();
    }
}
