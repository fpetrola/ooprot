package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final MedioDePago respaldo;
    public Cajero(MedioDePago respaldo) { this.respaldo = respaldo; }

    public boolean admiteCon(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta respaldo) { return respaldo.admite(importe); }
        return respaldo.admite(importe);
    }
}
