package com.empresa.proyecto.domain;

/**
 * Paga con el saldo que regaló otra persona.
 */
public final class ValeDeRegalo implements MedioDePago {

    private final Dinero saldo;

    public ValeDeRegalo(Dinero saldo) {
        this.saldo = saldo;
    }

    @Override
    public boolean admite(Dinero importe) {
        return saldo.cubre(importe);
    }
}
