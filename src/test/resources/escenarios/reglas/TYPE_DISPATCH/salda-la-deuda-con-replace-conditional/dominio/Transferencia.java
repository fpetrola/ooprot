package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Transferencia implements MedioDePago {

    @Override
    public boolean admite(Dinero importe) {
        return !importe.equals(Dinero.CERO);
    }

    @Override
    public boolean esTarjeta() {
        return false;
    }

    @Override
    public String nombre() {
        return "transferencia";
    }
}
