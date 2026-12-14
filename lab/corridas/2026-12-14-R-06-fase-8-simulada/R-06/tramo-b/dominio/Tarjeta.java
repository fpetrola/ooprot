package com.empresa.proyecto.domain;

/**
 * Paga con el credito que le da el banco.
 */
public final class Tarjeta implements MedioDePago {

    private final Dinero limite;

    private Dinero consumido = Dinero.CERO;

    public Tarjeta(Dinero limite) {
        this.limite = limite;
    }

    @Override
    public void pagar(Dinero importe) {
        Dinero conElPago = consumido.sumar(importe);
        if (!limite.cubre(conElPago)) {
            throw new IllegalStateException("La tarjeta no tiene limite para el pago");
        }
        consumido = conElPago;
    }
}
