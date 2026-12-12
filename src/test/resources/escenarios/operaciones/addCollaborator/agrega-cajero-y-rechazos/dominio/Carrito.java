package com.empresa.proyecto.domain;

/** Junta lo que un cliente quiere comprar. */
public class Carrito {

    private final Dinero total;

    public Carrito(Dinero total) {
        this.total = total;
    }

    public Dinero conRecargo(Dinero recargo) {
        return total.sumar(recargo);
    }
}
