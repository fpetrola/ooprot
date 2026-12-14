package com.empresa.proyecto.domain;

/**
 * Paga con un monto regalado.
 */
public final class ValeDeRegalo implements MedioDePago {

    private final Dinero monto;

    public ValeDeRegalo(Dinero monto) {
        this.monto = monto;
    }

    @Override
    public boolean esVale() {
        return true;
    }

    @Override
    public boolean cubre(Dinero importe) {
        return monto.cubre(importe);
    }
}
