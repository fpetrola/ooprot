package com.empresa.proyecto.domain;

/**
 * Compra en la tienda con su medio de pago preferido.
 */
public final class Cliente {

    private final ValeDeRegalo medioPreferido;

    public Cliente(ValeDeRegalo medioPreferido) {
        this.medioPreferido = medioPreferido;
    }

    public boolean puedePagar(Dinero importe) {
        return medioPreferido.saldoTrasPagar(importe).cubre(importe);
    }
}
