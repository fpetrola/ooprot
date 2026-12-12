package com.empresa.proyecto.domain;

/** Junta lo que un cliente quiere comprar (con la deuda de exponer sus importes). */
public class Carrito {

    private final Dinero subtotal;

    private final Dinero impuestos;

    private final Dinero envio;

    private final Dinero recargo;

    public Carrito(Dinero subtotal, Dinero impuestos, Dinero envio, Dinero recargo) {
        this.subtotal = subtotal;
        this.impuestos = impuestos;
        this.envio = envio;
        this.recargo = recargo;
    }

    public Dinero subtotal() {
        return subtotal;
    }

    public Dinero impuestos() {
        return impuestos;
    }

    public Dinero envio() {
        return envio;
    }

    public Dinero recargo() {
        return recargo;
    }
}
