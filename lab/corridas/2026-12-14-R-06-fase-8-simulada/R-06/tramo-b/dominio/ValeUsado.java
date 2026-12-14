package com.empresa.proyecto.domain;

/**
 * Vale que ya pago una compra.
 */
public final class ValeUsado implements UsoDeVale {

    @Override
    public UsoDeVale usar(Dinero monto, Dinero importe) {
        throw new IllegalStateException("El vale ya se uso");
    }
}
