package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Distancia {

    private final BigDecimal kilometros;

    public Distancia(BigDecimal kilometros) {
        if (!(kilometros != null)) {
            throw new IllegalArgumentException("Distancia: no se cumple kilometros != null");
        }
        if (!(kilometros.signum() >= 0)) {
            throw new IllegalArgumentException("Distancia: no se cumple kilometros.signum() >= 0");
        }
        this.kilometros = kilometros;
    }

    public Dinero cobrarCon(Dinero tarifaPorKilometro) {
        return tarifaPorKilometro.multiplicarPor(kilometros);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Distancia comparado && Objects.equals(this.kilometros, comparado.kilometros);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.kilometros);
    }
}
