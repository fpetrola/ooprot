package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        Dinero total = importe;
        switch (medio) {
            case Tarjeta tarjeta:
                total = tarjeta.conRecargo(total);
                break;
            case Efectivo efectivo:
                contador.sube(comision);
            default:
                total = total.sumar(comision);
        }
        return total;
    }
}
