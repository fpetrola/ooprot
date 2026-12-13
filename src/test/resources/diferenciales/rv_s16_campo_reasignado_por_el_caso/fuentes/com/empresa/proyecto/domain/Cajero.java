package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    private MedioDePago medio = new Efectivo();
    public Cajero(Dinero comision) { this.comision = comision; }

    public void cambiarA(MedioDePago otro) { medio = otro; }
    public Dinero recargoPara(Dinero importe) {
        boolean admite = medio.admite(importe);
        if (medio instanceof Tarjeta tarjeta) { return tarjeta.conRecargo(importe); }
        return admite ? importe : comision;
    }
}
