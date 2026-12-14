package com.empresa.proyecto.domain;

/**
 * Paga una compra del cliente.
 */
public interface MedioDePago {

    boolean esVale();

    boolean cubre(Dinero importe);
}
