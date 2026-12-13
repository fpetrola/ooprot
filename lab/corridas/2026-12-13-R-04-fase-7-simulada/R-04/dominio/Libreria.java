package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Atiende a los clientes registrados.
 */
public final class Libreria {

    private final List<Cliente> clientes = new ArrayList<>();

    public Cliente registrar(Clave clave) {
        Cliente cliente = new Cliente(clave);
        clientes.add(cliente);
        return cliente;
    }
}
