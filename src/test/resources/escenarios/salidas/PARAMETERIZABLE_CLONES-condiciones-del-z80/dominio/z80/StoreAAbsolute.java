package com.empresa.proyecto.domain.z80;

/**
 * Writes register A to a fixed address (LD (nn),A).
 */
public final class StoreAAbsolute implements Instruction {

    @Override
    public void executeOn(Z80 cpu) {
        cpu.storeAAbsolute();
    }
}
