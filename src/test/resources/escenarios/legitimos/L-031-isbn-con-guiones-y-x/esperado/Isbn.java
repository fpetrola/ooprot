package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Isbn {

    private final String texto;

    public Isbn(String texto) {
        if (!(texto.length() >= 10)) {
            throw new IllegalArgumentException("Isbn: no se cumple texto.length() >= 10");
        }
        this.texto = texto;
    }

    public int verificador() {
        int suma = 0;
        int peso = 10;
        for (char c : texto.toCharArray()) {
            if (c == '-') {
                continue;
            }
            if (c == 'X') {
                suma += 10;
            } else {
                suma += peso * (c - '0');
            }
            peso--;
        }
        return suma % 11;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Isbn comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
