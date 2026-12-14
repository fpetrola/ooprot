package com.empresa.proyecto.domain;

/** Paga con billetes en la caja. */
public final class Efectivo implements MedioDePago {
    private final Dinero disponible;
    public Efectivo(Dinero disponible) { this.disponible = disponible; }
    @Override public boolean admite(Dinero importe) { return disponible.cubre(importe); }
    @Override public boolean esTarjeta() { return false; }
    @Override public String nombre() { return "efectivo"; }
    @Override public int nivel() { return 1; }
}
