package com.empresa.proyecto.domain;

import java.util.Objects;

public final class CarritoId {

    private final long numero;

    public CarritoId(long numero) {
        if (!(numero > 0)) {
            throw new IllegalArgumentException("CarritoId: no se cumple numero > 0");
        }
        this.numero = numero;
    }

    public CarritoId siguiente() {
        return new CarritoId(numero + 1);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof CarritoId comparado && Objects.equals(this.numero, comparado.numero);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.numero);
    }
}
