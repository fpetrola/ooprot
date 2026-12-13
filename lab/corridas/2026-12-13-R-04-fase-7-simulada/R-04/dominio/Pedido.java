package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;

/**
 * Junta los libros de una compra que el cliente puede retomar.
 */
public final class Pedido {

    private final Ticket ticket;

    private final Map<Libro, Cantidad> cantidades = new HashMap<>();

    public Pedido(Ticket ticket) {
        this.ticket = ticket;
    }

    public void agregar(Libro libro, Cantidad cantidad) {
        cantidades.merge(libro, cantidad, Cantidad::sumar);
    }

    public boolean tiene(Ticket otro) {
        return ticket.equals(otro);
    }
}
