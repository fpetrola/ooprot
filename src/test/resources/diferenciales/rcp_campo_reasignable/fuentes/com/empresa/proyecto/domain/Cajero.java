package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private Dinero tope = Dinero.CERO;

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta) {
            return importe.sumar(tope);
        }
        return importe;
    }

    public void subirTope(Dinero otro) {
        tope = tope.sumar(otro);
    }

}
