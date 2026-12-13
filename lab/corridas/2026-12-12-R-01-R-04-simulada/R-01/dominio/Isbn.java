package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Isbn {

    private final String codigo;

    public Isbn(String codigo) {
        if (!(!codigo.isBlank())) {
            throw new IllegalArgumentException("Isbn: no se cumple !codigo.isBlank()");
        }
        this.codigo = codigo;
    }

    public boolean esValido() {
        return codigo.length() == 13;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Isbn comparado && Objects.equals(this.codigo, comparado.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.codigo);
    }
}
