package com.empresa.proyecto.domain.z80;

/**
 * Adds one register into another (ADD).
 */
public final class Add implements Instruction {

    private final Register source;

    private final Register destination;

    public Add(Register source, Register destination) {
        this.source = source;
        this.destination = destination;
    }

    @Override
    public void executeOn(Z80 cpu) {
        cpu.add(source, destination);
    }
}
