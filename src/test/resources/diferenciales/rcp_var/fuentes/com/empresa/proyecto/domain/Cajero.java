package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private final Auditor auditor = new Auditor();

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public Dinero recargoPara(MedioDePago medio, Dinero importe) {
        if (medio instanceof Tarjeta) {
            return importe.sumar(comision);
        }
        var elegido = medio;
        return auditor.auditar(elegido, importe);
    }

}
