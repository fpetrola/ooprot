package com.empresa.proyecto.domain;
/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, int cuotas) {
        if (medio instanceof Tarjeta) {
            switch (cuotas) {
                case 7:
                    return importe.sumar(comision);
                default:
                    return comision;
            }
        }
        return importe;
    }
}
