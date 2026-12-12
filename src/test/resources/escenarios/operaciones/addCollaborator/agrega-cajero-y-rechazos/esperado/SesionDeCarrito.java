package com.empresa.proyecto.domain;

/**
 * Recuerda el carrito de un cliente mientras compra.
 */
public class SesionDeCarrito {

    private final Carrito carrito;

    private final Cajero cajero;

    public SesionDeCarrito(Carrito carrito, Cajero cajero) {
        this.carrito = carrito;
        this.cajero = cajero;
    }

    public Dinero aPagar(Dinero recargo) {
        return carrito.conRecargo(recargo);
    }

    public boolean esDe(Carrito otro) {
        return carrito.equals(otro);
    }
}
