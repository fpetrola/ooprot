package com.empresa.proyecto.domain;

/** El código que identifica a una edición de un libro. */
public record Isbn(String codigo) {

    public boolean esDeLaEditorial(Isbn prefijo) {
        return codigo.startsWith(prefijo.codigo);
    }
}
