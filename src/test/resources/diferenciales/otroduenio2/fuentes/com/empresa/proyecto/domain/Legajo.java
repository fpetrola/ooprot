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

    public Dinero recargoDe(Dinero base) {
        return Estado.D.recargoPara(base).sumar(fase.recargoPara(tasa));
    }
}
