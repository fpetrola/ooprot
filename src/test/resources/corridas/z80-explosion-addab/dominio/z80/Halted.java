package com.empresa.proyecto.domain.z80;

/**
 * Keeps the CPU idle after a HALT.
 */
public final class Halted implements ExecutionState {

    @Override
    public void step(Z80 cpu) {
        // a halted CPU stays idle until reset or interrupt
    }
}
