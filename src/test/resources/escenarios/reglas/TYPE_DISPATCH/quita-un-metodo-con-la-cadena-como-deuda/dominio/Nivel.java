package com.empresa.proyecto.domain;

public enum Nivel {
    BAJO(1), ALTO(2);
    private final int veces;
    Nivel(int veces) { this.veces = veces; }
    public Dinero aplicar(Dinero base) { return base.por(veces); }
}
