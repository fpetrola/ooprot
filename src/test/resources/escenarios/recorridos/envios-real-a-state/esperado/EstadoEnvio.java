package com.empresa.proyecto.domain;

/**
 * Decide cómo sigue el recorrido de un envío.
 */
public interface EstadoEnvio {

    EstadoEnvio retirar();

    EstadoEnvio partirHaciaDestino();

    EstadoEnvio entregar();
}
