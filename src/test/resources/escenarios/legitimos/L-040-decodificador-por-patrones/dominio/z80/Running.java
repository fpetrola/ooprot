package com.empresa.proyecto.domain.z80;

/**
 * Lets the CPU execute the next instruction.
 */
public final class Running implements ExecutionState {

    @Override
    public void step(Z80 cpu) {
        cpu.executeNext();
    }
}
