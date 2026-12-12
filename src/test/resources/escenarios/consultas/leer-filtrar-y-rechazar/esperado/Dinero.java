package com.empresa.proyecto.domain;

import java.math.BigDecimal;

/** Una cantidad de dinero. */
public class Dinero {

    private final BigDecimal monto;

    public Dinero(BigDecimal monto) {
        this.monto = monto;
    }

    public Dinero sumar(Dinero otro) {
        return new Dinero(monto.add(otro.monto));
    }
}
