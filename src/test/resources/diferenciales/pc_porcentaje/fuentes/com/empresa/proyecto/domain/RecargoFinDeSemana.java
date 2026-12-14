package com.empresa.proyecto.domain;

import java.math.BigDecimal;

/**
 * Recarga el diez por ciento los fines de semana.
 */
public final class RecargoFinDeSemana implements Ajuste {

    @Override
    public Monto aplicadoA(Monto monto) {
        return monto.por(new BigDecimal("1.10"));
    }
}
