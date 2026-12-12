package com.empresa.proyecto.domain;

/** Cobra el total de un carrito con un medio de pago. */
public class Cajero {

    private final Dinero cobrado;

    public Cajero(Dinero cobrado) {
        this.cobrado = cobrado;
    }

    public Dinero cobrar(Carrito carrito, MedioDePago medio) {
        return medio.pagar(carrito.total().sumar(cobrado));
    }
}
