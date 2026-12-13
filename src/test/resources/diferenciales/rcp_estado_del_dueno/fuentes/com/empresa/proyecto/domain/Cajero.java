package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private Dinero cobrado = Dinero.CERO;

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta) {
            cobrado = cobrado.sumar(importe);
        }
        return cobrado;
    }

}
