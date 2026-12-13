package com.empresa.proyecto.domain;

/**
 * Espera que el repartidor retire el paquete.
 */
public final class Asignado implements EstadoEnvio {

    @Override
    public EstadoEnvio retirar() {
        return new Retirado();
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
