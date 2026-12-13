package com.empresa.proyecto.domain;

/**
 * Sigue el recorrido de un pedido hasta su entrega.
 */
public final class Envio {

    private final Pedido pedido;

    private final Repartidor repartidor;

    private EstadoEnvio estado = new Asignado();

    public Envio(Pedido pedido, Repartidor repartidor) {
        this.pedido = pedido;
        this.repartidor = repartidor;
    }

    public void retirar() {
        estado = estado.retirar();
    }

    public void partirHaciaDestino() {
        estado = estado.partirHaciaDestino();
    }

    public void entregar() {
        estado = estado.entregar();
    }

    public Dinero cotizarCon(Tarifa tarifa) {
        return pedido.cotizarCon(tarifa);
    }
}
