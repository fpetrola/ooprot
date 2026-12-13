package com.empresa.proyecto.domain;

/**
 * Sigue el recorrido de un pedido hasta su entrega.
 */
public final class Envio {

    private final Pedido pedido;

    private final Repartidor repartidor;

    private EstadoEnvio estado = EstadoEnvio.ASIGNADO;

    public Envio(Pedido pedido, Repartidor repartidor) {
        this.pedido = pedido;
        this.repartidor = repartidor;
    }

    public void retirar() {
        estado = estado.avanzarA(EstadoEnvio.RETIRADO);
    }

    public void partirHaciaDestino() {
        estado = estado.avanzarA(EstadoEnvio.EN_CAMINO);
    }

    public void entregar() {
        estado = estado.avanzarA(EstadoEnvio.ENTREGADO);
    }

    public boolean estaEn(EstadoEnvio consultado) {
        return estado.equals(consultado);
    }

    public Dinero cotizarCon(Tarifa tarifa) {
        return pedido.cotizarCon(tarifa);
    }
}
