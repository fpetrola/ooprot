package com.empresa.proyecto.domain;

/**
 * Paga una compra del cliente.
 */
public interface MedioDePago {

    void pagar(Dinero importe);
}
