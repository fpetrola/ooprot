package com.empresa.proyecto.domain;

import java.time.DayOfWeek;

/**
 * Vende las entradas de una muestra.
 */
public final class Museo {

    private final Dinero base;

    public Museo(Dinero base) {
        this.base = base;
    }

    public Dinero precioPara(DayOfWeek dia) {
        if (dia == DayOfWeek.WEDNESDAY) {
            return Dinero.CERO;
        }
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            return base.por(2);
        }
        return base;
    }
}
