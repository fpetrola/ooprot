package com.empresa.proyecto.domain;

/**
 * Un medio de pago con recargo.
 */
public record Tarjeta(Dinero recargo) implements MedioDePago {

    @Override
    public boolean admite(Dinero importe) {
        return importe.cubre(recargo);
    }
}
