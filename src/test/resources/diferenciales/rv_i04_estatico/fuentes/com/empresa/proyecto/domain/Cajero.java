package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    static Dinero ajuste(Dinero importe) { return importe.sumar(importe); }
    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta) { return ajuste(importe); }
        return importe;
    }
}
