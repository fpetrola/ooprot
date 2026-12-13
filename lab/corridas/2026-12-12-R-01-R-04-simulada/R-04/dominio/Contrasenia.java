package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Contrasenia {

    private final String texto;

    public Contrasenia(String texto) {
        if (!(texto.length() >= 8)) {
            throw new IllegalArgumentException("Contrasenia: no se cumple texto.length() >= 8");
        }
        this.texto = texto;
    }

    public boolean admite(String intento) {
        return texto.equals(intento.strip()) && !intento.isBlank();
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Contrasenia comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
