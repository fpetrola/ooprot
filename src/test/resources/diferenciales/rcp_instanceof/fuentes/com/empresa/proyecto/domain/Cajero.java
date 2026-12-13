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
        if (medio instanceof Tarjeta) {
            return importe.sumar(comision);
        }
        if (medio instanceof Efectivo) {
            return Dinero.CERO;
        }
        return importe;
    }

}
