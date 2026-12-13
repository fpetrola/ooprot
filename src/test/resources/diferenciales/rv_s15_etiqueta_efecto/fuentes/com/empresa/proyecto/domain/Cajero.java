package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        if (medio.tipo(importe.sumar(comision)).equals("tarjeta")) { return comision; }
        return importe;
    }
}
