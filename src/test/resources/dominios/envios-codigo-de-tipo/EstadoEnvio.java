package com.empresa.proyecto.domain;

import java.util.Objects;

public final class EstadoEnvio {

    public static final EstadoEnvio ASIGNADO = new EstadoEnvio(0);

    public static final EstadoEnvio RETIRADO = new EstadoEnvio(1);

    public static final EstadoEnvio EN_CAMINO = new EstadoEnvio(2);

    public static final EstadoEnvio ENTREGADO = new EstadoEnvio(3);

    private final int etapa;

    public EstadoEnvio(int etapa) {
        if (!(etapa >= 0)) {
            throw new IllegalArgumentException("EstadoEnvio: no se cumple etapa >= 0");
        }
        if (!(etapa <= 3)) {
            throw new IllegalArgumentException("EstadoEnvio: no se cumple etapa <= 3");
        }
        this.etapa = etapa;
    }

    public EstadoEnvio avanzarA(EstadoEnvio siguiente) {
        if (siguiente.etapa != etapa + 1) {
            throw new IllegalStateException("Transición de estado inválida");
        }
        return siguiente;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof EstadoEnvio comparado && Objects.equals(this.etapa, comparado.etapa);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.etapa);
    }
}
