package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        return switch (medio) {
            case null -> comision;
            case Tarjeta tarjeta -> tarjeta.conRecargo(importe);
            default -> importe;
        };
    }
}
