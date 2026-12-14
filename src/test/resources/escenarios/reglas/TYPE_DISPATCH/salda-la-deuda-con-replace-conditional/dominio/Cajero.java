package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio.esTarjeta()) {
            return importe.sumar(comision);
        }
        return importe;
    }

    public Dinero descuentoPara(MedioDePago medio, Dinero importe) {
        if (medio.nombre().equals("efectivo")) {
            return Dinero.CERO;
        }
        return importe;
    }

}
