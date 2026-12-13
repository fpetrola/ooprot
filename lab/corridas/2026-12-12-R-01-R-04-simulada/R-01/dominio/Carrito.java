package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Junta los libros que un cliente quiere comprar.
 */
public final class Carrito {

    private final List<Item> items = new ArrayList<>();

    private final Catalogo catalogo;

    public void agregar(String isbn, int cantidad) {
        items.add(new Item(isbn, cantidad));
    }

    public List<String> listar() {
        return items.stream().map(item -> item.toString()).toList();
    }

    public Carrito(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public void agregarValidado(Isbn isbn, int cantidad) {
        if (!catalogo.vende(isbn)) {
            throw new IllegalArgumentException("La librería no vende ese libro");
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("Cantidad inválida");
        }
        items.add(new Item(isbn.toString(), cantidad));
    }

    public int cantidadDe(String isbn) {
        int total = 0;
        for (Item item : items) {
            if (item.equals(new Item(isbn, 1))) {
                total++;
            }
        }
        return total;
    }
}
