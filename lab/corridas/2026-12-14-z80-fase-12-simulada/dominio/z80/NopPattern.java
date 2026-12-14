package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of NOP (00000000).
 */
public final class NopPattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xFF, 0x00);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new Nop().executeOn(cpu);
    }
}
