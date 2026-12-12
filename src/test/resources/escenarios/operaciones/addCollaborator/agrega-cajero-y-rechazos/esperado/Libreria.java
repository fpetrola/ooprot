package com.empresa.proyecto.domain;

/**
 * Atiende a los clientes de la librería.
 */
public class Libreria {

    private final Cajero cajero;

    public Libreria(Cajero cajero) {
        this.cajero = cajero;
    }

    public SesionDeCarrito sesionPara(Carrito carrito) {
        return new SesionDeCarrito(carrito, cajero);
    }

    public Dinero cobrar(Carrito carrito) {
        return cajero.cobrar(carrito);
    }
}
