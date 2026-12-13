package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Compra libros en la librería con sus carritos.
 */
public final class Comprador {

    private final Contrasenia contrasenia;

    private final List<Carrito> carritos = new ArrayList<>();

    public Comprador(Contrasenia contrasenia) {
        this.contrasenia = contrasenia;
    }

    public Carrito abrirCarrito() {
        Carrito carrito = new Carrito();
        carritos.add(carrito);
        return carrito;
    }

    public boolean admite(String intento) {
        return contrasenia.admite(intento);
    }

    public Carrito carritoAbierto(int posicion) {
        return carritos.get(posicion);
    }

    public Carrito ultimoCarrito() {
        return carritos.getLast();
    }
}
