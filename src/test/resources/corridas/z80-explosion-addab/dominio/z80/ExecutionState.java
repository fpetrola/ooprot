package com.empresa.proyecto.domain.z80;

/**
 * Decides whether the CPU advances on each step.
 */
public interface ExecutionState {

    void step(Z80 cpu);
}
