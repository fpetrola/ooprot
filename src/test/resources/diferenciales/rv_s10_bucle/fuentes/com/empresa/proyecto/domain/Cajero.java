package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        Dinero total = importe;
        while (!contador.sube(comision)) {
            if (medio instanceof Tarjeta) { break; }
            total = total.sumar(comision);
            if (medio instanceof Efectivo) { continue; }
            total = total.sumar(importe);
        }
        do {
            total = total.sumar(comision);
        } while (medio instanceof Transferencia && !contador.sube(importe.sumar(comision)));
        return total;
    }
}
