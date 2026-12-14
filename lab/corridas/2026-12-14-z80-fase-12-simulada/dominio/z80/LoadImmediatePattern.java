package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of LD r,n (00rrr110).
 */
public final class LoadImmediatePattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xC7, 0x06);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new LoadImmediate(opcode.registerAt(3)).executeOn(cpu);
    }
}
