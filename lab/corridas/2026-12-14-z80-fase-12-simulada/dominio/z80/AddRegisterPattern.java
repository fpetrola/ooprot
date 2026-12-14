package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of ADD A,r (10000rrr).
 */
public final class AddRegisterPattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xF8, 0x80);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new Add(opcode.registerAt(0), Register.A).executeOn(cpu);
    }
}
