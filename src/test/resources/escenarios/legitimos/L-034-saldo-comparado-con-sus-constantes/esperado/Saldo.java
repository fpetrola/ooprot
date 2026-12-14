package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Saldo {

    public static final Saldo CERO = new Saldo(BigDecimal.ZERO);

    public static final Saldo TOPE = new Saldo(BigDecimal.TEN);

    private final BigDecimal monto;

    public Saldo(BigDecimal monto) {
        if (!(monto != null)) {
            throw new IllegalArgumentException("Saldo: no se cumple monto != null");
        }
        this.monto = monto;
    }

    public Saldo sumar(Saldo otro) {
        if (otro.equals(CERO)) {
            return this;
        }
        if (this.equals(CERO)) {
            return otro;
        }
        if (otro.equals(TOPE)) {
            return TOPE;
        }
        return new Saldo(monto.add(otro.monto));
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Saldo comparado && Objects.equals(this.monto, comparado.monto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.monto);
    }
}
