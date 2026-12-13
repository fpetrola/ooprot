package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {
    private final Dinero comision;
    public Cajero(Dinero comision) { this.comision = comision; }

    public Dinero recargoPara(MedioDePago medio, Dinero importe, Contador contador) {
        Dinero base = switch (medio) {
            case Tarjeta tarjeta -> {
                if (contador.sube(importe)) { yield tarjeta.conRecargo(importe); }
                yield comision;
            }
            case Efectivo efectivo -> importe;
            case MedioDePago otro -> { contador.sube(comision); yield otro.admite(importe) ? importe.sumar(comision) : comision; }
        };
        return base.sumar(comision);
    }
}
