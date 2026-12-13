package com.empresa.proyecto.domain;

/**
 * Cotiza el costo de un envío para el comercio.
 */
public final class Tarifa {

    private final Dinero base;

    private final Dinero porKilometro;

    private final Dinero porKilo;

    public Tarifa(Dinero base, Dinero porKilometro, Dinero porKilo) {
        this.base = base;
        this.porKilometro = porKilometro;
        this.porKilo = porKilo;
    }

    public Dinero cotizar(Distancia distancia, Peso peso, Urgencia urgencia) {
        Dinero subtotal = base.sumar(distancia.cobrarCon(porKilometro)).sumar(peso.cobrarCon(porKilo));
        return urgencia.recargar(subtotal);
    }
}
