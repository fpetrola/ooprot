package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Apodo {

    private final String texto;

    public Apodo(String texto) {
        if (!(texto != null)) {
            throw new IllegalArgumentException("Apodo: no se cumple texto != null");
        }
        this.texto = texto;
    }

    public String mostrarCon(String nombre) {
        if (texto.equals("")) {
            return nombre;
        }
        if (texto.equals("-")) {
            return nombre;
        }
        return nombre + " (" + texto + ")";
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Apodo comparado && Objects.equals(this.texto, comparado.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.texto);
    }
}
