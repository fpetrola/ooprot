package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Rotativo implements MedioDePago {
    private final Cajero cajero;
    public Rotativo(Cajero cajero) { this.cajero = cajero; }
    @Override
    public boolean admite(Dinero importe) { cajero.cambiarA(new Tarjeta(importe)); return true; }
}
