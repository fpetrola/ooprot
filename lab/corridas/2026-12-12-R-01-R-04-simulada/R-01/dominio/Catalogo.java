package com.empresa.proyecto.domain;

import java.util.Set;
import java.util.HashSet;

/**
 * Sabe qué libros vende la librería.
 */
public final class Catalogo {

    private final Set<Isbn> isbns = new HashSet<>();

    public boolean vende(Isbn isbn) {
        return isbns.contains(isbn);
    }

    public void incorporar(Isbn isbn) {
        isbns.add(isbn);
    }
}
