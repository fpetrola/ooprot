package com.empresa.proyecto.domain;

/**
 * Vale que todavia no pago ninguna compra.
 */
public final class ValeSinUsar implements UsoDeVale {

    @Override
    public UsoDeVale usar(Dinero monto, Dinero importe) {
        if (!monto.cubre(importe)) {
            throw new IllegalStateException("El vale no alcanza");
        }
        return new ValeUsado();
    }
}
