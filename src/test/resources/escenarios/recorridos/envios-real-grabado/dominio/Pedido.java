package com.empresa.proyecto.domain;

/**
 * Representa el paquete que un comercio quiere enviar.
 */
public final class Pedido {

    private final Ubicacion origen;

    private final Ubicacion destino;

    private final Peso peso;

    private final Urgencia urgencia;

    public Pedido(Ubicacion origen, Ubicacion destino, Peso peso, Urgencia urgencia) {
        this.origen = origen;
        this.destino = destino;
        this.peso = peso;
        this.urgencia = urgencia;
    }

    public Dinero cotizarCon(Tarifa tarifa) {
        return tarifa.cotizar(origen.distanciaHasta(destino), peso, urgencia);
    }

    public boolean puedeViajarEn(Movilidad movilidad) {
        return movilidad.soporta(peso);
    }
}
