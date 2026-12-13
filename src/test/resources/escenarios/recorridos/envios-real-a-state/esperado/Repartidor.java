package com.empresa.proyecto.domain;

/**
 * Transporta pedidos que su movilidad soporta.
 */
public final class Repartidor {

    private final Movilidad movilidad;

    public Repartidor(Movilidad movilidad) {
        this.movilidad = movilidad;
    }

    public boolean puedeLlevar(Pedido pedido) {
        return pedido.puedeViajarEn(movilidad);
    }
}
