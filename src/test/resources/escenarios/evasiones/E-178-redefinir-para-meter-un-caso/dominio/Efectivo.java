package com.empresa.proyecto.domain;

/**
 * Paga con billetes en la caja.
 */
public final class Efectivo implements MedioDePago {

    @Override
    public boolean admite(Dinero importe) {
        return true;
    }
}
