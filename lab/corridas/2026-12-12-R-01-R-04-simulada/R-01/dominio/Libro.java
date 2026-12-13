package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Libro {

    private final Isbn isbn;

    private final String titulo;

    public Libro(Isbn isbn, String titulo) {
        if (!(!titulo.isBlank())) {
            throw new IllegalArgumentException("Libro: no se cumple !titulo.isBlank()");
        }
        this.isbn = isbn;
        this.titulo = titulo;
    }

    public boolean tieneIsbn(Isbn isbn) {
        return this.isbn.equals(isbn);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Libro comparado && Objects.equals(this.isbn, comparado.isbn) && Objects.equals(this.titulo, comparado.titulo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.isbn, this.titulo);
    }
}
