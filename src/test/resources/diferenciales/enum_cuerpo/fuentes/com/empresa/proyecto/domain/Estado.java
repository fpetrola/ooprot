package com.empresa.proyecto.domain;

public enum Estado {

    A, B, C, D {
        @Override
        public Estado siguiente() {
            throw new IllegalStateException("cerrado");
        }
    };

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
}
