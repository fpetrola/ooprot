package com.empresa.proyecto.domain;

/**
 * Guarda el avance de un expediente.
 */
public final class Legajo {

    private final Dinero tasa;

    private Estado fase = Estado.C;

    public Legajo(Dinero tasa) {
        this.tasa = tasa;
    }

    public void avanzar() {
        fase = fase.siguiente();
    }

    public Dinero tasaActual() {
        return fase.equals(Estado.C) ? tasa : tasa.sumar(tasa);
    }
}
