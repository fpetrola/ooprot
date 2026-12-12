package com.empresa.proyecto.domain;

/**
 * Atiende a los clientes que compran libros.
 */
public final class Libreria {

    private final Catalogo catalogo;

    private final Cajero cajero;

    public Libreria(Catalogo catalogo, Cajero cajero) {
        this.catalogo = catalogo;
        this.cajero = cajero;
    }

    public SesionDeCarrito sesionNueva() {
        return new SesionDeCarrito(new Carrito(catalogo), cajero);
    }

    public Dinero vendido() {
        return cajero.vendido();
    }
}
