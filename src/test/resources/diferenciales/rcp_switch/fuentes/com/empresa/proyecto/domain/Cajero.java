package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        return switch (medio) {
            case Tarjeta tarjeta -> tarjeta.conRecargo(importe);
            case Efectivo efectivo -> Dinero.CERO;
            default -> importe.sumar(comision);
        };
    }

}
