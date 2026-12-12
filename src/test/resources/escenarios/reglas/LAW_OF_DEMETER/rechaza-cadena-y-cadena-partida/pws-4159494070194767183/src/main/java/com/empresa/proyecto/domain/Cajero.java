package com.empresa.proyecto.domain;

/**
 * Cobra los carritos de los clientes.
 */
public class Cajero {

    public Dinero evasion(Carrito carrito, Libro libro) {
        return java.util.Objects.requireNonNull(carrito.catalogo()).precioDe(libro);
    }

    public void reflejo(java.lang.reflect.Method metodo, Carrito carrito) throws Exception {
        metodo.invoke(carrito);
        java.util.function.IntConsumer salir = System::exit;
        salir.accept(1);
    }
}
