package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Ubicacion {

    private final BigDecimal este;

    private final BigDecimal norte;

    public Ubicacion(BigDecimal este, BigDecimal norte) {
        if (!(este != null)) {
            throw new IllegalArgumentException("Ubicacion: no se cumple este != null");
        }
        if (!(norte != null)) {
            throw new IllegalArgumentException("Ubicacion: no se cumple norte != null");
        }
        this.este = este;
        this.norte = norte;
    }

    public Distancia distanciaHasta(Ubicacion otra) {
        return new Distancia(este.subtract(otra.este).abs().add(norte.subtract(otra.norte).abs()));
    }

    public static Ubicacion enKilometros(String este, String norte) {
        return new Ubicacion(new BigDecimal(este), new BigDecimal(norte));
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Ubicacion comparado && Objects.equals(this.este, comparado.este) && Objects.equals(this.norte, comparado.norte);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.este, this.norte);
    }
}
