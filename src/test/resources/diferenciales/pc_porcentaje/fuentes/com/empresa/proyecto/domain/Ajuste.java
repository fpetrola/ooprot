package com.empresa.proyecto.domain;

/**
 * Ajusta el importe de una venta.
 */
public interface Ajuste {

    Monto aplicadoA(Monto monto);
}
