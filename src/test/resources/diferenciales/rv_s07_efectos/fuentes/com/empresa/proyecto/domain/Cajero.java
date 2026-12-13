package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        if (medio instanceof Tarjeta ? contador.sube(importe) : !contador.sube(comision)) { return importe.sumar(comision); }
        return importe;
    }
}
