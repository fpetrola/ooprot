package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private MedioDePago medio;

    public Cajero(Dinero comision, MedioDePago medio) {
        this.comision = comision;
        this.medio = medio;
    }

    public Dinero recargoPara(Dinero importe) {
        if (medio instanceof Efectivo || medio instanceof Transferencia) {
            return importe;
        }
        return importe.sumar(comision);
    }


    public void cambiarA(MedioDePago otro) {
        medio = otro;
    }
}
