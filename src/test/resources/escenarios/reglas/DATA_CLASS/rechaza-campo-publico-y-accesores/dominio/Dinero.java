package com.empresa.proyecto.domain;

import java.math.BigDecimal;

/** Una cantidad de dinero. */
public record Dinero(BigDecimal monto) {

    public Dinero sumar(Dinero otro) {
        return new Dinero(monto.add(otro.monto));
    }
}
