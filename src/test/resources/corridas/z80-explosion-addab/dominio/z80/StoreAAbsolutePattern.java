package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of LD (nn),A (00110010).
 */
public final class StoreAAbsolutePattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xFF, 0x32);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new StoreAAbsolute().executeOn(cpu);
    }
}
