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
        Dinero total = importe.sumar(comision);
        if (medio instanceof Efectivo) {
            return importe;
        }
        return total;
    }


    public void cambiarA(MedioDePago otro) {
        medio = otro;
    }
}
