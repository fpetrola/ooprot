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
        if (medio instanceof Tarjeta(Dinero recargo)) {
            return importe.sumar(recargo);
        }
        return importe;
    }

}
