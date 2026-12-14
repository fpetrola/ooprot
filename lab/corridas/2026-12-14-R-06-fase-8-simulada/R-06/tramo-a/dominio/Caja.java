package com.empresa.proyecto.domain;

/**
 * Cobra las compras de los clientes.
 */
public final class Caja {

    private Dinero recaudado = Dinero.CERO;

    public void cobrar(MedioDePago medio, Dinero importe) {
        boolean regalo = medio.esVale();
        recaudado = regalo || medio.cubre(importe) ? recaudado.sumar(importe) : recaudado;
    }

    public void registrar(MedioDePago medio, Dinero importe) {
        boolean regalo = medio.esVale();
        if (regalo) {
            recaudado = recaudado.sumar(importe);
        }
    }

    public Object[] resumen(Dinero importe) {
        return new Object[] { recaudado, importe };
    }
}
