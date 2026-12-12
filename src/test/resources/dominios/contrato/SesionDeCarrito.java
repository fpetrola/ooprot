package com.empresa.proyecto.domain;

/** Recuerda el carrito de un cliente mientras compra. */
public class SesionDeCarrito {

    private final Carrito carrito;

    public SesionDeCarrito(Carrito carrito) {
        this.carrito = carrito;
    }

    public Dinero aPagar() {
        return carrito.total();
    }
}
