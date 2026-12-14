package com.empresa.proyecto.domain.z80;

/**
 * Stops the CPU until it is reset (HALT).
 */
public final class Halt implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.halt();
    }
}
