package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of a family of instructions and runs the one it decodes.
 */
public interface OpcodePattern {

    boolean matches(Octet opcode);

    void executeOn(Octet opcode, Z80 cpu);
}
