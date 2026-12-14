package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Tarjeta implements MedioDePago {

    private final Dinero recargo;

    public Tarjeta(Dinero recargo) {
        this.recargo = recargo;
    }

    @Override
    public boolean admite(Dinero importe) {
        return importe.cubre(recargo);
    }

    public Dinero conRecargo(Dinero importe) {
        return importe.sumar(recargo);
    }

    @Override
    public boolean esTarjeta() {
        return true;
    }

    @Override
    public String nombre() {
        return "tarjeta";
    }
}
