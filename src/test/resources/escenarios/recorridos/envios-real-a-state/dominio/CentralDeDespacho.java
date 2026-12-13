package com.empresa.proyecto.domain;

import java.util.List;

/**
 * Asigna cada pedido a un repartidor capaz de llevarlo.
 */
public final class CentralDeDespacho {

    private final List<Repartidor> repartidores;

    public CentralDeDespacho(List<Repartidor> repartidores) {
        this.repartidores = repartidores;
    }

    public Envio despachar(Pedido pedido) {
        for (Repartidor repartidor : repartidores) {
            if (repartidor.puedeLlevar(pedido)) {
                return new Envio(pedido, repartidor);
            }
        }
        throw new IllegalStateException("Ningún repartidor puede llevar el pedido");
    }
}
