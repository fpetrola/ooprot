package com.empresa.proyecto.domain;

/**
 * Paga con lo que el cliente tiene acreditado.
 */
public final class SaldoAFavor implements MedioDePago {

    private final Dinero acreditado;

    private Dinero usado = Dinero.CERO;

    public SaldoAFavor(Dinero acreditado) {
        this.acreditado = acreditado;
    }

    @Override
    public void pagar(Dinero importe) {
        Dinero conElPago = usado.sumar(importe);
        if (!acreditado.cubre(conElPago)) {
            throw new IllegalStateException("El saldo a favor no puede quedar negativo");
        }
        usado = conElPago;
    }
}
