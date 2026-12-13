package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Libro {

    private final String isbn;

    public Libro(String isbn) {
        if (!(!isbn.isBlank())) {
            throw new IllegalArgumentException("Libro: no se cumple !isbn.isBlank()");
        }
        this.isbn = isbn;
    }

    public boolean esDeLaEditorial(String prefijo) {
        return isbn.startsWith(prefijo);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Libro comparado && Objects.equals(this.isbn, comparado.isbn);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.isbn);
    }
}
