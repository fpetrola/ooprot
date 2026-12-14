package com.empresa.proyecto.domain.z80;

/**
 * Does nothing for one instruction cycle.
 */
public final class Nop implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        // NOP has no effect beyond advancing PC, already done by fetch
    }
}
