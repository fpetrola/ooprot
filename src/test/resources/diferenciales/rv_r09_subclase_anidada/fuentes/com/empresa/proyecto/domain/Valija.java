package com.empresa.proyecto.domain;

/**
 * Guarda los vales.
 */
public final class Valija {
    public MedioDePago vale() { return new Vale(); }
    static final class Vale extends Efectivo implements Digital {
        @Override
        public Dinero costoDeRed(Dinero importe) { return importe; }
    }
}
