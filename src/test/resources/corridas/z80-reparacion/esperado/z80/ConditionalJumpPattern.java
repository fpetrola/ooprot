package com.empresa.proyecto.domain.z80;

/**
 * Recognizes the opcodes of JP cc,nn (110cc010).
 */
public final class ConditionalJumpPattern implements OpcodePattern {

    private BitPattern bits = new BitPattern(0xE7, 0xC2);

    @Override
    public boolean matches(Octet opcode) {
        return bits.matches(opcode);
    }

    @Override
    public void executeOn(Octet opcode, Z80 cpu) {
        new ConditionalJump(opcode.conditionAt(3)).executeOn(cpu);
    }
}
