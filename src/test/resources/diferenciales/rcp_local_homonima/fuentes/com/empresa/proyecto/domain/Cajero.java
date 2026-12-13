package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private final MedioDePago medio;

    private final MedioDePago respaldo;

    public Cajero(Dinero comision, MedioDePago medio) {
        this.comision = comision;
        this.medio = medio;
        this.respaldo = new Efectivo();
    }

    public Dinero recargoPara(Dinero importe) {
        MedioDePago medio = respaldo;
        if (medio instanceof Tarjeta) {
            return importe.sumar(comision);
        }
        return importe;
    }

}
