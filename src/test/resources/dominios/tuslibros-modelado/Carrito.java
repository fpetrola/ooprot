package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;

/**
 * Junta los libros que un cliente quiere comprar.
 */
public final class Carrito {

    private final Catalogo catalogo;

    private final Map<Libro, Cantidad> cantidades = new HashMap<>();

    public Carrito(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public void agregar(Libro libro, Cantidad cantidad) {
        cantidades.put(libro, cantidad);
    }

    public Dinero total() {
        Dinero total = Dinero.CERO;
        for (Libro libro : cantidades.keySet()) {
            total = total.sumar(cantidades.get(libro).totalPara(catalogo.precioDe(libro)));
        }
        return total;
    }
}
