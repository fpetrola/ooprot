package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Junta los libros que un cliente quiere comprar. */
public class Carrito {

    private final Catalogo catalogo;

    private final List<Libro> libros = new ArrayList<>();

    public Carrito(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public void agregar(Libro libro) {
        libros.add(libro);
    }

    public Dinero total() {
        var cero = new Dinero(BigDecimal.ZERO);
        return libros.stream().map(libro -> catalogo.precioDe(libro)).reduce(cero, (uno, otro) -> uno.sumar(otro));
    }
}
