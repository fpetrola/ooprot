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
        if (medio.tipo().equals("tarjeta")) {
            return importe.sumar(comision);
        }
        if ("efectivo".equals(medio.tipo())) {
            return Dinero.CERO;
        }
        return importe;
    }

}
