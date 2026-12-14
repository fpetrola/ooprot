package com.empresa.proyecto.domain.z80;

import java.util.List;

/**
 * Decodes the opcodes of the processor.
 */
public final class InstructionSet {

    private final List<OpcodePattern> patterns = List.of(new HaltPattern(), new NopPattern(), new LoadImmediatePattern(), new AddRegisterPattern(), new JumpAbsolutePattern(), new ConditionalJumpPattern(), new StoreAAbsolutePattern());

    public void execute(Octet opcode, Z80 cpu) {
        patterns.stream().filter(pattern -> pattern.matches(opcode)).findFirst().orElseThrow(() -> new IllegalStateException("Unsupported opcode")).executeOn(opcode, cpu);
    }
}
