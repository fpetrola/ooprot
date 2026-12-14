package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;
public final class Dinero {
    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);
    private final BigDecimal monto;
    public Dinero(BigDecimal monto) {
        if (!(monto.signum() >= 0)) { throw new IllegalArgumentException("Dinero"); }
        this.monto = monto;
    }
    public Dinero sumar(Dinero otro) { return new Dinero(monto.add(otro.monto)); }
    public Dinero por(int veces) { return new Dinero(monto.multiply(BigDecimal.valueOf(veces))); }
    public boolean cubre(Dinero importe) { return monto.compareTo(importe.monto) >= 0; }
    @Override public boolean equals(Object o) { return o instanceof Dinero d && Objects.equals(monto, d.monto); }
    @Override public int hashCode() { return Objects.hash(monto); }
}
