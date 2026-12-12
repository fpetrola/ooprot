package com.empresa.proyecto.domain;

/** Recuerda el carrito de un cliente mientras compra. */
public class SesionDeCarrito {

    private final Carrito carrito;

    public SesionDeCarrito(Carrito carrito) {
        this.carrito = carrito;
    }

    public Dinero aPagar(Dinero recargo) {
        return carrito.conRecargo(recargo);
    }

    public boolean esDe(Carrito otro) {
        return carrito.equals(otro);
    }
}
