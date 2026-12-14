package com.empresa.proyecto.domain;

import java.time.DayOfWeek;

/**
 * Vende las entradas de una función.
 */
public final class Teatro {

    private final Dinero base;

    public Teatro(Dinero base) {
        this.base = base;
    }

    public Dinero precioPara(DayOfWeek dia) {
        return switch(dia) {
            case SATURDAY, SUNDAY ->
                base.por(3);
            case WEDNESDAY ->
                base;
            default ->
                base.por(2);
        };
    }
}
