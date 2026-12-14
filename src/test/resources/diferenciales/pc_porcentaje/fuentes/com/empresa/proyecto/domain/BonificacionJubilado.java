package com.empresa.proyecto.domain;

import java.math.BigDecimal;

/**
 * Bonifica el quince por ciento a los jubilados.
 */
public final class BonificacionJubilado implements Ajuste {

    @Override
    public Monto aplicadoA(Monto monto) {
        return monto.por(new BigDecimal("0.85"));
    }
}
