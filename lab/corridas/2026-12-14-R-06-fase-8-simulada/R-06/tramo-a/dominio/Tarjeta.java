package com.empresa.proyecto.domain;

/**
 * Paga con el credito que le da el banco.
 */
public final class Tarjeta implements MedioDePago {

    private final Dinero limite;

    public Tarjeta(Dinero limite) {
        this.limite = limite;
    }

    @Override
    public boolean esVale() {
        return false;
    }

    @Override
    public boolean cubre(Dinero importe) {
        return limite.cubre(importe);
    }
}
