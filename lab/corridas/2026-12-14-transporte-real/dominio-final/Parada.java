package com.empresa.proyecto.domain.transporte;

import java.util.Objects;

public final class Parada {

    private final Ciudad ciudad;

    private final int kilometro;

    public Parada(Ciudad ciudad, int kilometro) {
        if (!(kilometro >= 0)) {
            throw new IllegalArgumentException("Parada: no se cumple kilometro >= 0");
        }
        this.ciudad = ciudad;
        this.kilometro = kilometro;
    }

    public int kilometrosHasta(Parada destino) {
        return destino.kilometro - kilometro;
    }

    public boolean estaEn(Ciudad nombre) {
        return ciudad.esLaMisma(nombre);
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
