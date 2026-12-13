package com.empresa.proyecto.domain;

/**
 * Guarda la tarifa de cada estado.
 */
public final class Tarifario {
    public Dinero de(Estado estado, Dinero base) {
        return switch (estado) {
            case A -> base;
            case B, C -> base.sumar(base);
            default -> Dinero.CERO;
        };
    }
}
