package com.empresa.proyecto.domain;

/**
 * Paga con el crédito que le da el banco.
 */
public final class Tarjeta {

    private final Dinero limite;

    public Tarjeta(Dinero limite) {
        this.limite = limite;
    }

    public boolean admite(Dinero importe) {
        return limite.cubre(importe);
    }
}
