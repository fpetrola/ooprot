package com.empresa.proyecto.domain;

/**
 * Une dos momentos de una gestión.
 */
public record Tramo(Estado desde, Estado hasta) {

    public Tramo extendidoHasta(Estado fin) {
        return new Tramo(desde, fin);
    }
}
