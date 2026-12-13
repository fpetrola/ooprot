package com.empresa.proyecto.domain;

/**
 * Cobra el total de un carrito con un medio de pago.
 */
public final class Cajero {

    private final Dinero envio;

    public Cajero(Dinero envio) {
        this.envio = envio;
    }

    public Dinero cobrar(Carrito carrito, MedioDePago medio) {
        if (medio instanceof Tarjeta tarjeta) {
            return tarjeta.conRecargo(carrito.total());
        }
        if (medio instanceof Efectivo) {
            return carrito.total();
        }
        return carrito.total().sumar(envio);
    }

    public Dinero cotizar(Carrito carrito, MedioDePago medio) {
        return switch (medio) {
            case Tarjeta tarjeta -> tarjeta.conRecargo(carrito.total());
            case ValeDeRegalo vale -> carrito.total().sumar(envio);
            default -> carrito.total();
        };
    }
}
