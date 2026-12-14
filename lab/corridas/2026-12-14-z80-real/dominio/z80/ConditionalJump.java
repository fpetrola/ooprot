package com.empresa.proyecto.domain.z80;

/**
 * Jumps to a fixed address when its condition holds (JP cc,nn).
 */
public final class ConditionalJump implements Instruction {

    private final Condition condition;

    public ConditionalJump(Condition condition) {
        this.condition = condition;
    }

    @Override
    public void executeOn(Z80 cpu) {
        cpu.jumpAbsoluteIf(condition);
    }
}
