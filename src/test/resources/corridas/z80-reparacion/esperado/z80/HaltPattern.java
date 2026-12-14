package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of HALT (01110110).
 */
public final class HaltPattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xFF, 0x76);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new Halt().executeOn(cpu);
    }
}
