package com.empresa.proyecto.domain;

import java.util.HashMap;
import java.util.Map;

/** Conoce el precio de cada libro. */
public class Catalogo {

    private final Map<Libro, Dinero> precios = new HashMap<>();

    public Dinero precioDe(Libro libro) {
        return precios.get(libro);
    }
}
