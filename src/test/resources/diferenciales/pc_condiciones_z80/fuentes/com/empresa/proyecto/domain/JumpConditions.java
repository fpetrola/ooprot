package com.empresa.proyecto.domain;

import java.util.List;

/**
 * Reúne las condiciones de salto del procesador.
 */
public final class JumpConditions {

    public List<Condition> all() {
        return List.of(new IfZero(), new IfNotZero(), new IfCarry(), new IfNoCarry());
    }
}
