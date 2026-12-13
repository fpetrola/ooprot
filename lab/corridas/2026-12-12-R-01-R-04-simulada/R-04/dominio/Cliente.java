package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;
import java.util.List;

/**
 * Compra libros en la librería.
 */
public final class Cliente {

    private final Credencial credencial;

    private final Map<CarritoId, Carrito> carritos = new HashMap<>();

    public Cliente(Credencial credencial) {
        this.credencial = credencial;
    }

    public CarritoId abrirCarrito(long numero) {
        CarritoId id = new CarritoId(numero);
        carritos.put(id, new Carrito());
        return id;
    }

    public void agregarA(CarritoId carritoId, Libro libro, Cantidad cantidad) {
        carritos.get(carritoId).agregar(libro, cantidad);
    }

    public boolean seIdentificaCon(String usuario, String clave) {
        return credencial.coincideCon(usuario, clave);
    }

    public List<CarritoId> carritosAbiertos() {
        return carritos.keySet().stream().map(id -> id.siguiente()).toList();
    }
}
