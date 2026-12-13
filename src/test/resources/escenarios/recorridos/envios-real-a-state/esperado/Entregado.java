package com.empresa.proyecto.domain;

/**
 * Cierra el recorrido de un envío que llegó a destino.
 */
public final class Entregado implements EstadoEnvio {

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
        throw new IllegalStateException("Transición de estado inválida");
    }
}
