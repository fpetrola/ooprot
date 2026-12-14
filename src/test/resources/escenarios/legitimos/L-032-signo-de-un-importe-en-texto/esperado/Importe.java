package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Importe {

    private final String texto;

    public Importe(String texto) {
        if (!(!texto.isEmpty())) {
            throw new IllegalArgumentException("Importe: no se cumple !texto.isEmpty()");
        }
        this.texto = texto;
    }

    public int signo() {
        char primero = texto.charAt(0);
        if (primero == '-') {
            return -1;
        }
        if (primero == '+') {
            return 1;
        }
        return texto.equals("0") ? 0 : 1;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Importe comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
