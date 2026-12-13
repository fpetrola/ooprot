package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Tarjeta implements MedioDePago {
    private final Dinero recargo;
    public Tarjeta(Dinero recargo) { this.recargo = recargo; }
    @Override
    public boolean admite(Dinero importe) { return importe.cubre(recargo); }
    static Dinero ajuste(Dinero importe) { return importe; }
}
