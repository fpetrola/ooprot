package com.empresa.proyecto.domain;

/**
 * Topes de la caja.
 */
public interface Limites {
    Dinero TOPE = new Dinero(new java.math.BigDecimal(100));
}
