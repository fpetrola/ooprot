package com.empresa.proyecto.domain;

/**
 * Cuenta las consultas.
 */
public final class Contador {
    private Dinero total = Dinero.CERO;
    public boolean sube(Dinero paso) { total = total.sumar(paso); return total.cubre(paso.sumar(paso)); }
    public Dinero total() { return total; }
}
