package com.empresa.proyecto.domain.z80;

/**
 * Moves execution to a fixed address (JP nn).
 */
public final class JumpAbsolute implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.jumpAbsolute();
    }
}
