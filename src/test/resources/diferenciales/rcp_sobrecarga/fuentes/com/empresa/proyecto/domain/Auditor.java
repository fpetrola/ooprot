package com.empresa.proyecto.domain;

/**
 * Revisa los cobros.
 */
public final class Auditor {

    public Auditor() {
    }

    public Dinero auditar(MedioDePago medio, Dinero importe) {
        return importe;
    }

    public Dinero auditar(Efectivo medio, Dinero importe) {
        return Dinero.CERO;
    }
}
