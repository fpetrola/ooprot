package com.empresa.proyecto.domain;

/**
 * Guarda el saldo que un cliente recibió de regalo.
 */
public final class ValeDeRegalo {

    private final Dinero saldo;

    public ValeDeRegalo(Dinero saldo) {
        this.saldo = saldo;
    }

    public Dinero saldoTrasPagar(Dinero importe) {
        return saldo.sumar(importe);
    }
}
