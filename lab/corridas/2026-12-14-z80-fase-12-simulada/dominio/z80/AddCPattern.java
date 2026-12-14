package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcode of ADD A,C.
 */
public final class AddCPattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xFF, 0x81);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new Add(Register.C, Register.A).executeOn(cpu);
    }
}
