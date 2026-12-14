package com.empresa.proyecto.domain;

import java.util.Objects;

/**
 * Guarda un byte de la memoria o de un registro de la CPU.
 */
public final class Octeto {

    private final int valor;

    public Octeto(int valor) {
        if (!(valor >= 0 && valor <= 255)) {
            throw new IllegalArgumentException("Octeto: no se cumple valor >= 0 && valor <= 255");
        }
        this.valor = valor;
    }

    public Octeto siguiente() {
        return new Octeto((valor + 1) % 256);
    }

    public boolean esCero() {
        return valor == 0;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Octeto otro && valor == otro.valor;
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }
}
