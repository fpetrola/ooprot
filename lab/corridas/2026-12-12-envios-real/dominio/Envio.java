package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Sigue el recorrido de un pedido hasta su entrega.
 */
public final class Envio {

    private final Pedido pedido;

    private final Repartidor repartidor;

    private final List<EstadoEnvio> historial = new ArrayList<>();

    public Envio(Pedido pedido, Repartidor repartidor) {
        this.pedido = pedido;
        this.repartidor = repartidor;
    }

    public void retirar() {
        avanzarA(EstadoEnvio.RETIRADO);
    }

    public void partirHaciaDestino() {
        avanzarA(EstadoEnvio.EN_CAMINO);
    }

    public void entregar() {
        avanzarA(EstadoEnvio.ENTREGADO);
    }

    public boolean estaEn(EstadoEnvio consultado) {
        return estadoActual().equals(consultado);
    }

    public Dinero cotizarCon(Tarifa tarifa) {
        return pedido.cotizarCon(tarifa);
    }

    private void avanzarA(EstadoEnvio siguiente) {
        historial.add(estadoActual().avanzarA(siguiente));
    }

    private EstadoEnvio estadoActual() {
        if (historial.isEmpty()) {
            return EstadoEnvio.ASIGNADO;
        }
        return historial.get(historial.size() - 1);
    }
}
