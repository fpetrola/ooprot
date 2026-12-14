package com.empresa.proyecto.domain.z80;

/**
 * Applies the effect of one opcode on the CPU.
 */
public interface Instruction {

    void executeOn(Z80 cpu);
}
