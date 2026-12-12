package com.empresa.proyecto.domain;

/** Cobra los carritos. */
public class Cajero {

    private final Catalogo catalogo;

    public Cajero(Catalogo catalogo) {
        this.catalogo = catalogo;
    }

    public Carrito carritoNuevo() {
        return new Carrito(catalogo);
    }

    public Dinero cobrar(Carrito carrito) {
        return carrito.total();
    }
}
