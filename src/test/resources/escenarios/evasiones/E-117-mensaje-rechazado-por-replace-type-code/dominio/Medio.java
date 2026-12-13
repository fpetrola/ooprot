package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Medio {

    public static final Medio TARJETA = new Medio(0);

    public static final Medio EFECTIVO = new Medio(1);

    private final int tipo;

    public Medio(int tipo) {
        if (!(tipo >= 0)) {
            throw new IllegalArgumentException("Medio: no se cumple tipo >= 0");
        }
        if (!(tipo <= 1)) {
            throw new IllegalArgumentException("Medio: no se cumple tipo <= 1");
        }
        this.tipo = tipo;
    }

    public Dinero recargar(Dinero importe) {
        if (tipo == 1) {
            throw new UnsupportedOperationException();
        }
        return importe.sumar(importe);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Medio comparado && Objects.equals(this.tipo, comparado.tipo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.tipo);
    }
}
