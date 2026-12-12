package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Dinero {

    private final BigDecimal monto;

    public Dinero(BigDecimal monto) {
        this.monto = monto;
    }

    public Dinero sumar(Dinero otro) {
        return new Dinero(monto.add(otro.monto));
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
