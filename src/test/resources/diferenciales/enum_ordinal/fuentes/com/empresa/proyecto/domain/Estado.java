package com.empresa.proyecto.domain;

public enum Estado {

    A, B, C, D;

    public Estado siguiente() {
        if (this == D) {
            throw new IllegalStateException("fin");
        }
        return switch (this) {
            case A -> B;
            case B -> C;
            default -> D;
        };
    }

    public int paso() {
        return ordinal();
    }
}
