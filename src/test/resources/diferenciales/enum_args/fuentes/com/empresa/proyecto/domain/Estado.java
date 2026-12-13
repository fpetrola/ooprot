package com.empresa.proyecto.domain;

public enum Estado {

    A(0), B(1), C(2), D(3);

    private final int etapa;

    Estado(int etapa) {
        this.etapa = etapa;
    }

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
