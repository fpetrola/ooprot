package com.empresa.proyecto.domain;

import java.time.DayOfWeek;

/**
 * Cobra el paso por la cabina.
 */
public final class Peaje {

    private final Dinero base;

    public Peaje(Dinero base) {
        this.base = base;
    }

    public Dinero cobrar(DayOfWeek dia, int ejes) {
        Dinero total = base.por(ejes);
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            total = total.por(2);
        }
        if (ejes > 2 && (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY)) {
            total = total.sumar(base);
        }
        return total;
    }
}
