package com.empresa.proyecto.domain;

/**
 * Cobra las compras de los clientes.
 */
public final class Caja {

    private Dinero recaudado = Dinero.CERO;

    public void cobrar(MedioDePago medio, Dinero importe) {
        medio.pagar(importe);
        recaudado = recaudado.sumar(importe);
    }
}
