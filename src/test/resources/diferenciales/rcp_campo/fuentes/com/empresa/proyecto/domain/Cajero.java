package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private final MedioDePago medio;

    public Cajero(Dinero comision, MedioDePago medio) {
        this.comision = comision;
        this.medio = medio;
    }

    public Dinero recargoPara(Dinero importe) {
        if (this.medio instanceof Tarjeta tarjeta) {
            return tarjeta.conRecargo(importe);
        }
        return medio instanceof Efectivo ? importe : importe.sumar(comision);
    }

}
