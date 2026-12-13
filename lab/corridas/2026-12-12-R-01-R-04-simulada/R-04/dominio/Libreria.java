package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Atiende a los clientes registrados.
 */
public final class Libreria {

    private final List<Cliente> clientes = new ArrayList<>();

    public void registrar(Cliente cliente) {
        clientes.add(cliente);
    }

    public Cliente ingresar(String usuario, String clave) {
        return clientes.stream().filter(c -> c.seIdentificaCon(usuario, clave)).findFirst().orElseThrow(() -> new IllegalArgumentException("Usuario o clave incorrectos"));
    }

    public void agregar(String usuario, String clave, CarritoId carritoId, Libro libro, Cantidad cantidad) {
        ingresar(usuario, clave).agregarA(carritoId, libro, cantidad);
    }
}
