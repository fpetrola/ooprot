package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;
import java.util.List;

/**
 * Junta los libros que un cliente quiere comprar.
 */
public final class Canasta {

    private final Catalogo catalogo;

    private final Map<Libro, Cantidad> cantidades = new HashMap<>();

    public Canasta(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public void agregar(Libro libro, Cantidad cantidad) {
        cantidades.merge(libro, cantidad, Cantidad::sumar);
    }

    public Cantidad cantidadDe(Libro libro) {
        return cantidades.get(libro);
    }

    public boolean contiene(Libro libro) {
        return cantidades.containsKey(libro);
    }

    public void listarEn(List<String> listado) {
        cantidades.forEach((libro, cantidad) -> listado.add(libro + " x " + cantidad));
    }
}
