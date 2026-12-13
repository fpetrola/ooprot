package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Movilidad {

    public static final Movilidad BICICLETA = new Movilidad(Peso.kilos("5"));

    public static final Movilidad MOTO = new Movilidad(Peso.kilos("20"));

    public static final Movilidad UTILITARIO = new Movilidad(Peso.kilos("500"));

    private final Peso cargaMaxima;

    public Movilidad(Peso cargaMaxima) {
        if (!(cargaMaxima != null)) {
            throw new IllegalArgumentException("Movilidad: no se cumple cargaMaxima != null");
        }
        this.cargaMaxima = cargaMaxima;
    }

    public boolean soporta(Peso peso) {
        return peso.cabeEn(cargaMaxima);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Movilidad comparado && Objects.equals(this.cargaMaxima, comparado.cargaMaxima);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.cargaMaxima);
    }
}
