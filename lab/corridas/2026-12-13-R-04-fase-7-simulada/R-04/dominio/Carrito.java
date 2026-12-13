package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;

/**
 * Junta los libros que un cliente quiere comprar.
 */
public final class Carrito {

    private final Map<Libro, Cantidad> cantidades = new HashMap<>();

    public void agregar(Libro libro, Cantidad cantidad) {
        cantidades.merge(libro, cantidad, Cantidad::sumar);
    }
}
