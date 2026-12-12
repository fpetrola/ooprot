package com.empresa.proyecto.domain;

/**
 * Recuerda el carrito de un cliente mientras compra.
 */
public final class SesionDeCarrito {

    private final Carrito carrito;

    private final Cajero cajero;

    public SesionDeCarrito(Carrito carrito, Cajero cajero) {
        this.carrito = carrito;
        this.cajero = cajero;
    }

    public void agregar(Libro libro, Cantidad cantidad) {
        carrito.agregar(libro, cantidad);
    }

    public Dinero aPagar() {
        return carrito.total();
    }

    public Dinero pagar() {
        return cajero.cobrar(carrito);
    }
}
