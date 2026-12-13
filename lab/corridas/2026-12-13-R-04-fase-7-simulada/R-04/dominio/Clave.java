package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Clave {

    private final int resumen;

    public Clave(int resumen) {
        this.resumen = resumen;
    }

    public boolean admite(String intento) {
        return resumen == intento.hashCode();
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Clave comparado && Objects.equals(this.resumen, comparado.resumen);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.resumen);
    }
}
