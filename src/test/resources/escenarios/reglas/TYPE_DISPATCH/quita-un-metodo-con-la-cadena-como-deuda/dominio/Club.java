package com.empresa.proyecto.domain;

/** Cobra la cuota de sus socios. */
public final class Club {
    private final Nivel nivel;
    private final Dinero cuota;
    public Club(Nivel nivel, Dinero cuota) { this.nivel = nivel; this.cuota = cuota; }
    public Dinero cobrar() {
        if (nivel == Nivel.BAJO) { return cuota; }
        if (nivel == Nivel.ALTO) { return cuota.por(2); }
        return cuota;
    }
    public Dinero invitar() {
        if (nivel == Nivel.ALTO) { return Dinero.CERO; }
        if (nivel == Nivel.BAJO) { return cuota; }
        return cuota;
    }
}
