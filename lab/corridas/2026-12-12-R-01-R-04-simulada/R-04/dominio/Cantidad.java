package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Cantidad {

    private final int unidades;

    public Cantidad(int unidades) {
        if (!(unidades > 0)) {
            throw new IllegalArgumentException("Cantidad: no se cumple unidades > 0");
        }
        this.unidades = unidades;
    }

    public Cantidad sumar(Cantidad otra) {
        return new Cantidad(unidades + otra.unidades);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Cantidad comparado && Objects.equals(this.unidades, comparado.unidades);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.unidades);
    }
}
