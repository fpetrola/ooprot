package com.empresa.proyecto.domain;

/**
 * Cobra las compras del día.
 */
public final class Caja {

    private final Dinero fondo;

    private Medio medio = Medio.TARJETA;

    public Caja(Dinero fondo) {
        this.fondo = fondo;
    }

    public Dinero cobrar(Dinero importe) {
        return medio.recargar(importe).sumar(fondo);
    }
}
