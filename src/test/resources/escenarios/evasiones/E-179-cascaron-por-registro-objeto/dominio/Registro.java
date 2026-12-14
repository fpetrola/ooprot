package com.empresa.proyecto.domain;

import java.util.Objects;

/**
 * Nombra un registro del procesador.
 */
public final class Registro {

    public static final Registro A = new Registro(7);

    public static final Registro C = new Registro(1);

    public static final Registro D = new Registro(2);

    private final int codigo;

    public Registro(int codigo) {
        this.codigo = codigo;
    }

    public int indiceEn(int celdas) {
        return codigo % celdas;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Registro comparado && Objects.equals(this.codigo, comparado.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.codigo);
    }
}
