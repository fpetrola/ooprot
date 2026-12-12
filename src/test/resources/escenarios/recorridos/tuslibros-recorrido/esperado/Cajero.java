package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Cobra los carritos de la librería.
 */
public final class Cajero {

    private final List<Dinero> ventas = new ArrayList<>();

    public Dinero cobrar(Carrito carrito) {
        Dinero total = carrito.total();
        ventas.add(total);
        return total;
    }

    public Dinero vendido() {
        Dinero suma = Dinero.CERO;
        for (Dinero venta : ventas) {
            suma = suma.sumar(venta);
        }
        return suma;
    }
}
