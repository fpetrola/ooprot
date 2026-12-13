package com.empresa.proyecto.domain;

import static com.empresa.proyecto.domain.Estado.C;

/**
 * Guarda el avance de un expediente.
 */
public final class Legajo {

    private final Dinero tasa;

    private Estado fase = C;

    public Legajo(Dinero tasa) {
        this.tasa = tasa;
    }

    public void avanzar() {
        fase = fase.siguiente();
    }
}
