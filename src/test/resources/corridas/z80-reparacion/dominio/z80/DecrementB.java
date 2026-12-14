package com.empresa.proyecto.domain.z80;

/**
 * Decrements register B by one (DEC B).
 */
public final class DecrementB implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.decrementB();
    }
}
