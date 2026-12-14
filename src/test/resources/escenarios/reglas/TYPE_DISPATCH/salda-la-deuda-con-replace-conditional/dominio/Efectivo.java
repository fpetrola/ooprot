package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Efectivo implements MedioDePago {

    @Override
    public boolean admite(Dinero importe) {
        return true;
    }

    @Override
    public boolean esTarjeta() {
        return false;
    }

    @Override
    public String nombre() {
        return "efectivo";
    }
}
