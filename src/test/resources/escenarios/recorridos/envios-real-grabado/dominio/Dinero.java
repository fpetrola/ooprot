package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Dinero {

    public static final Dinero CERO = new Dinero(BigDecimal.ZERO);

    private final BigDecimal monto;

    public Dinero(BigDecimal monto) {
        if (!(monto != null)) {
            throw new IllegalArgumentException("Dinero: no se cumple monto != null");
        }
        if (!(monto.signum() >= 0)) {
            throw new IllegalArgumentException("Dinero: no se cumple monto.signum() >= 0");
        }
        this.monto = monto;
    }

    public Dinero sumar(Dinero otro) {
        return new Dinero(monto.add(otro.monto));
    }

    public Dinero multiplicarPor(BigDecimal factor) {
        return new Dinero(monto.multiply(factor).setScale(2, java.math.RoundingMode.HALF_UP));
    }

    public static Dinero pesos(String monto) {
        return new Dinero(new BigDecimal(monto));
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Dinero comparado && Objects.equals(this.monto, comparado.monto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.monto);
    }
}
