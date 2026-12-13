package com.empresa.proyecto.domain;

/**
 * Base de las cajas.
 */
public class Caja {
    protected final Dinero tope = new Dinero(new java.math.BigDecimal(100));
}
