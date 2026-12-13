package com.empresa.proyecto.domain;

/**
 * Cómo paga un cliente.
 */
public interface MedioDePago {
    int TOPE = 0;
    boolean admite(Dinero importe);
}
