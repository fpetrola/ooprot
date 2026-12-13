package com.empresa.proyecto.domain;

/**
 * Cómo paga un cliente.
 */
public interface MedioDePago {
    Dinero TOPE = new Dinero(new java.math.BigDecimal(1));
    boolean admite(Dinero importe);
}
