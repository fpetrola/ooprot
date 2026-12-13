package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public class Efectivo implements MedioDePago {
    @Override
    public boolean admite(Dinero importe) { return true; }
}
