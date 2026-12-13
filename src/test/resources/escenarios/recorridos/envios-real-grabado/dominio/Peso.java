package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Peso {

    private final BigDecimal kilos;

    public Peso(BigDecimal kilos) {
        if (!(kilos != null)) {
            throw new IllegalArgumentException("Peso: no se cumple kilos != null");
        }
        if (!(kilos.signum() > 0)) {
            throw new IllegalArgumentException("Peso: no se cumple kilos.signum() > 0");
        }
        this.kilos = kilos;
    }

    public boolean cabeEn(Peso maximo) {
        return kilos.compareTo(maximo.kilos) <= 0;
    }

    public Dinero cobrarCon(Dinero tarifaPorKilo) {
        return tarifaPorKilo.multiplicarPor(kilos);
    }

    public static Peso kilos(String kilos) {
        return new Peso(new BigDecimal(kilos));
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Peso comparado && Objects.equals(this.kilos, comparado.kilos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.kilos);
    }
}
