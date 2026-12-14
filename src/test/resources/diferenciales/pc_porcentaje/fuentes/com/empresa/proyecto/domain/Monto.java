package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Representa un importe en pesos.
 */
public final class Monto {

    private final BigDecimal valor;

    public Monto(BigDecimal valor) {
        this.valor = valor;
    }

    public Monto por(BigDecimal factor) {
        return new Monto(valor.multiply(factor));
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Monto otro && valor.compareTo(otro.valor) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor.stripTrailingZeros());
    }

    @Override
    public String toString() {
        return valor.toPlainString();
    }
}
