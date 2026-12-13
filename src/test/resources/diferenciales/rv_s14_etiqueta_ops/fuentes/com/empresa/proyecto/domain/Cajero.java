package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        if (medio.tipo(importe) == "tarjeta") { return comision; }
        if (medio.tipo(importe).length() == 8) { return importe.sumar(comision); }
        if (medio.tipo(importe).equals("transf") && contador.sube(importe)) { return importe.sumar(importe); }
        return importe;
    }
}
