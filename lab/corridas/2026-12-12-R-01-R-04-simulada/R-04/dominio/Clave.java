package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Clave {

    private final String texto;

    public Clave(String texto) {
        if (!(texto.length() >= 8)) {
            throw new IllegalArgumentException("Clave: no se cumple texto.length() >= 8");
        }
        this.texto = texto;
    }

    public boolean esLaMismaQue(String intento) {
        return texto.equals(intento);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Clave comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
