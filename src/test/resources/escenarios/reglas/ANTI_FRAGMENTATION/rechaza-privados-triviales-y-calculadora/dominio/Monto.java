package com.empresa.proyecto.domain;

/** Una cantidad acumulada. */
public record Monto(int valor) {

    public Monto sumar(int otro) {
        return new Monto(valor + otro);
    }

    public boolean supera(int tope) {
        return valor > tope;
    }
}
