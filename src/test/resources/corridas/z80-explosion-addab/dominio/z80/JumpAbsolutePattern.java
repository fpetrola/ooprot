package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of JP nn (11000011).
 */
public final class JumpAbsolutePattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xFF, 0xC3);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new JumpAbsolute().executeOn(cpu);
    }
}
