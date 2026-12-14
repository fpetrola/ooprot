package com.empresa.proyecto.domain;

/**
 * Paga con el crédito que le da el banco.
 */
public final class Tarjeta implements MedioDePago {

    private final Dinero limite;

    public Tarjeta(Dinero limite) {
        this.limite = limite;
    }

    @Override
    public boolean admite(Dinero importe) {
        return limite.cubre(importe);
    }

    public Dinero conRecargo(Dinero importe) {
        return importe.sumar(importe);
    }
}
