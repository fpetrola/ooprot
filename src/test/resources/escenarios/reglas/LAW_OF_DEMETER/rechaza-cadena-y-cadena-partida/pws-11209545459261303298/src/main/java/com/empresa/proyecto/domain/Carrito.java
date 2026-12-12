package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.List;

/** Junta los libros que un cliente quiere comprar. */
public class Carrito {

    private final Catalogo catalogo;

    private final List<Libro> libros = new ArrayList<>();

    public Carrito(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public Catalogo catalogo() {
        return catalogo;
    }

    public Dinero total(Dinero inicial) {
        Dinero suma = inicial;
        for (Libro libro : libros) {
            suma = suma.sumar(catalogo.precioDe(libro));
        }
        return suma;
    }
}
