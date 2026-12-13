package com.empresa.proyecto.domain;

/** Da los turnos de atención del mostrador. */
public final class Turnero {

    private Turno actual = new Turno(0);

    public boolean yaAtendio(Turno turno) {
        return !actual.vieneAntesDe(turno);
    }
}
