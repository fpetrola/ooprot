package com.empresa.proyecto.domain;

/**
 * Un medio de pago concreto.
 */
public final class Tarjeta implements MedioDePago {
    /**
     * Tabla de montos.
     */
    static final class Tabla { static final Dinero BASE = new Dinero(new java.math.BigDecimal(1)); }
    private final Dinero recargo;
    public Tarjeta(Dinero recargo) { this.recargo = recargo; }
    @Override
    public boolean admite(Dinero importe) { return importe.cubre(recargo); }
    public Dinero conRecargo(Dinero importe) { return importe.sumar(recargo); }
}
