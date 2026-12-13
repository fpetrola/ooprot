package com.empresa.proyecto.domain;

import java.util.Objects;

public final class NombreDeUsuario {

    private final String texto;

    public NombreDeUsuario(String texto) {
        if (!(texto.matches("[a-z0-9._]{3,20}"))) {
            throw new IllegalArgumentException("NombreDeUsuario: no se cumple texto.matches(\"[a-z0-9._]{3,20}\")");
        }
        this.texto = texto;
    }

    public boolean esCorto() {
        return texto.length() < 6;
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
