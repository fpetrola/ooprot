package com.empresa.proyecto.domain;

/** Cobra los carritos de la librería. */
public class Cajero {

    private final Dinero recargo;

    public Cajero(Dinero recargo) {
        this.recargo = recargo;
    }

    public Dinero cobrar(Carrito carrito) {
        return carrito.conRecargo(recargo);
    }
}
