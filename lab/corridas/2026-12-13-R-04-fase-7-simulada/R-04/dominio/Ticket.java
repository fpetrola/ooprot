package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Ticket {

    private final long numero;

    public Ticket(long numero) {
        if (!(numero > 0)) {
            throw new IllegalArgumentException("Ticket: no se cumple numero > 0");
        }
        this.numero = numero;
    }

    public Ticket siguiente() {
        return new Ticket(numero + 1);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Ticket comparado && Objects.equals(this.numero, comparado.numero);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.numero);
    }
}
