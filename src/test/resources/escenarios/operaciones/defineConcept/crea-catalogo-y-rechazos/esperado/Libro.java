package com.empresa.proyecto.domain;

/** Un libro que se puede vender, identificado por su ISBN. */
public record Libro(String isbn) {

    public boolean esDeLaEditorial(String prefijo) {
        return isbn.startsWith(prefijo);
    }
}
