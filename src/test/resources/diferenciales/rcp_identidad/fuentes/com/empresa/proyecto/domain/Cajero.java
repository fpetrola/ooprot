package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    public Cajero(Dinero comision) {
        this.comision = comision;
    }

    public boolean esElPreferido(MedioDePago medio, MedioDePago preferido) {
        if (medio instanceof Efectivo) {
            return false;
        }
        return medio == preferido && medio.admite(comision);
    }

}
