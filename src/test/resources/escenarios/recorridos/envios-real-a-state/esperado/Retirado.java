package com.empresa.proyecto.domain;

/**
 * Tiene el paquete en manos del repartidor.
 */
public final class Retirado implements EstadoEnvio {

    @Override
    public EstadoEnvio retirar() {
        throw new IllegalStateException("Transición de estado inválida");
    }

    @Override
    public EstadoEnvio partirHaciaDestino() {
        return new EnCamino();
    }

    @Override
    public EstadoEnvio entregar() {
        throw new IllegalStateException("Transición de estado inválida");
    }
}
