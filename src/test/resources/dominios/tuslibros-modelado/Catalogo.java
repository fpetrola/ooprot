package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;

/**
 * Conoce el precio de cada libro que vende la librería.
 */
public final class Catalogo {

    private final Map<Libro, Dinero> precios = new HashMap<>();

    public void registrar(Libro libro, Dinero precio) {
        precios.put(libro, precio);
    }

    public Dinero precioDe(Libro libro) {
        return precios.get(libro);
    }
}
