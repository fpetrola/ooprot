package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Compra libros con varios carritos abiertos a la vez.
 */
public final class Cliente {

    private final Clave clave;

    private final List<Carrito> carritos = new ArrayList<>();

    public Cliente(Clave clave) {
        this.clave = clave;
    }

    public void verificar(String intento) {
        if (!clave.admite(intento)) {
            throw new IllegalArgumentException("Clave incorrecta");
        }
    }

    public Carrito abrirCarrito() {
        Carrito carrito = new Carrito();
        carritos.add(carrito);
        return carrito;
    }

    public void agregarEn(Carrito carrito, Libro libro, Cantidad cantidad) {
        if (!carritos.contains(carrito)) {
            throw new IllegalArgumentException("El carrito no es de este cliente");
        }
        carrito.agregar(libro, cantidad);
    }
}
