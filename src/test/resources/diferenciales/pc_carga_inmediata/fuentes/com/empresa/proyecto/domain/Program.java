package com.empresa.proyecto.domain;

import java.util.List;

/**
 * Arma el programa de prueba.
 */
public final class Program {

    public List<Instruction> steps() {
        return List.of(new LoadAImmediate(), new LoadBImmediate(), new LoadAImmediate());
    }
}
