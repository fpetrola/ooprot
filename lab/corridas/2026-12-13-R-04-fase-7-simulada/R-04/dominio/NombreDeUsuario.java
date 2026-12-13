package com.empresa.proyecto.domain;

import java.util.Objects;

public final class NombreDeUsuario {

    private final String texto;

    public NombreDeUsuario(String texto) {
        if (!(!texto.isBlank())) {
            throw new IllegalArgumentException("NombreDeUsuario: no se cumple !texto.isBlank()");
        }
        this.texto = texto;
    }

    public boolean esValido() {
        return texto.matches("[a-z][a-z0-9]{2,}");
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof NombreDeUsuario comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
