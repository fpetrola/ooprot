package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Tarjeta implements MedioDePago {
    @Override
    public boolean admite(Dinero importe) { return importe.cubre(Dinero.CERO); }
    @Override
    public String tipo(Dinero importe) { return "tarjeta"; }
}
