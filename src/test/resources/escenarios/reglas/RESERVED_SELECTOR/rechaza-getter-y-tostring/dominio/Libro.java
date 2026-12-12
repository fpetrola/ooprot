package com.empresa.proyecto.domain;

/** Un libro que se puede vender. */
public class Libro {

    private final Isbn isbn;

    public Libro(Isbn isbn) {
        this.isbn = isbn;
    }

    public boolean esDeEditorial(int prefijo) {
        return isbn.esDeEditorial(prefijo);
    }
}
