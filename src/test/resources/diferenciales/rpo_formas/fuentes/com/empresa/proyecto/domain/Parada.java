package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Parada {

    private final String ciudad;

    private final int kilometro;

    public Parada(String ciudad, int kilometro) {
        if (!(ciudad != null && !ciudad.isBlank())) {
            throw new IllegalArgumentException("Parada: no se cumple ciudad != null && !ciudad.isBlank()");
        }
        if (!(kilometro >= 0)) {
            throw new IllegalArgumentException("Parada: no se cumple kilometro >= 0");
        }
        this.ciudad = ciudad;
        this.kilometro = kilometro;
    }

    public int kilometrosHasta(Parada destino) {
        return destino.kilometro - kilometro;
    }

    public boolean estaEn(String nombre) {
        return nombre.equals(ciudad);
    }

    public boolean mismaCiudadQue(Parada otra) {
        return Objects.equals(ciudad, otra.ciudad);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Parada comparado && Objects.equals(this.ciudad, comparado.ciudad) && Objects.equals(this.kilometro, comparado.kilometro);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.ciudad, this.kilometro);
    }
}
