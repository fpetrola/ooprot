package com.empresa.proyecto.domain;

import java.util.Objects;

/** El número de atención que recibe un cliente. */
public final class Turno {

    private final int numero;

    public Turno(int numero) {
        if (!(numero >= 0)) {
            throw new IllegalArgumentException("Invariante violada: numero >= 0");
        }
        this.numero = numero;
    }

    public Turno siguiente() {
        return new Turno(numero + 1);
    }

    public boolean vieneAntesDe(Turno otro) {
        return numero < otro.numero;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Turno otro && numero == otro.numero;
    }

    @Override
    public int hashCode() {
        return Objects.hash(numero);
    }
}
