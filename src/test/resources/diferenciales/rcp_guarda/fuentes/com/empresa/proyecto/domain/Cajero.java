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
            case Tarjeta tarjeta when tarjeta.admite(importe) -> tarjeta.conRecargo(importe);
            default -> importe;
        };
    }

}
