package com.empresa.proyecto.domain;

import java.time.DayOfWeek;

/**
 * Cobra el estacionamiento de un día.
 */
public final class Tarifa {

    private final DayOfWeek dia;

    private final Dinero base;

    public Tarifa(DayOfWeek dia, Dinero base) {
        this.dia = dia;
        this.base = base;
    }

    public Dinero cobrar(int horas) {
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            return base.por(horas).por(2);
        }
        return base.por(horas);
    }

    public Dinero reservar() {
        if (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY) {
            return base.por(3);
        }
        return base;
    }
}
