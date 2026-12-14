package com.empresa.proyecto.domain.z80;

import java.util.Objects;

/**
 * Loads the next byte into a register (LD r,n).
 */
public final class LoadImmediate implements Instruction {

    private final Register register;

    public LoadImmediate(Register register) {
        this.register = register;
    }

    @Override
    public void executeOn(Z80 cpu) {
        cpu.loadImmediate(register);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof LoadImmediate comparado && Objects.equals(this.register, comparado.register);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.register);
    }
}
