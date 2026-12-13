package com.empresa.proyecto.domain;

/**
 * Lleva el envío hacia su destino.
 */
public final class EnCamino implements EstadoEnvio {

    @Override
    public EstadoEnvio retirar() {
        throw new IllegalStateException("Transición de estado inválida");
    }

    @Override
    public EstadoEnvio partirHaciaDestino() {
        throw new IllegalStateException("Transición de estado inválida");
    }

    @Override
    public EstadoEnvio entregar() {
        return new Entregado();
    }
}
