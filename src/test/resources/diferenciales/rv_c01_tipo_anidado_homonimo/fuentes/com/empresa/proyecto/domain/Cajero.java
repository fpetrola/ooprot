package com.empresa.proyecto.domain;
/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    /**
     * Tabla de montos.
     */
    static final class Tabla { static final Dinero BASE = new Dinero(new java.math.BigDecimal(100)); }
    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta) { return importe.sumar(Tabla.BASE); }
        return importe;
    }
}
