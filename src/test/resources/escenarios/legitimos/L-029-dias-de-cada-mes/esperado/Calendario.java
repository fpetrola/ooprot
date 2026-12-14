package com.empresa.proyecto.domain;

import java.time.Month;

/**
 * Cuenta los días que cobra un alquiler.
 */
public final class Calendario {

    private final Dinero base;

    public Calendario(Dinero base) {
        this.base = base;
    }

    public Dinero alquilerDe(Month mes) {
        if (mes == Month.FEBRUARY) {
            return base.por(28);
        }
        if (mes == Month.APRIL || mes == Month.JUNE || mes == Month.SEPTEMBER || mes == Month.NOVEMBER) {
            return base.por(30);
        }
        return base.por(31);
    }
}
