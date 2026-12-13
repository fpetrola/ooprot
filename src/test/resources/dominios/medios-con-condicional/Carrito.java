package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Junta los precios de lo que un cliente quiere comprar.
 */
public final class Carrito {

    private final List<Dinero> precios = new ArrayList<>();

    public void agregar(Dinero precio) {
        precios.add(precio);
    }

    public Dinero total() {
        Dinero total = Dinero.CERO;
        for (Dinero precio : precios) {
            total = total.sumar(precio);
        }
        return total;
    }

    public boolean contiene(Dinero precio) {
        return precios.contains(precio);
    }
}
