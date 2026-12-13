package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        Dinero total = importe;
        switch (medio.tipo(importe)) {
            case "tarjeta":
                total = total.sumar(comision);
            case "efectivo":
                contador.sube(comision);
                break;
            default:
                total = total.sumar(importe);
        }
        return total;
    }
}
