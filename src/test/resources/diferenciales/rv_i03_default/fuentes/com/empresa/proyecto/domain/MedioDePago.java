package com.empresa.proyecto.domain;

/**
 * Cómo paga un cliente.
 */
public interface MedioDePago {
    boolean admite(Dinero importe);
    default boolean esTarjeta() { return false; }
}
