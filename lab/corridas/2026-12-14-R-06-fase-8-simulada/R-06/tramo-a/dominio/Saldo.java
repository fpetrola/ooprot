package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Saldo {

    private final Dinero acreditado;

    public Saldo(Dinero acreditado) {
        if (!(acreditado != null)) {
            throw new IllegalArgumentException("Saldo: no se cumple acreditado != null");
        }
        this.acreditado = acreditado;
    }

    public Saldo descontar(Dinero importe) {
        return new Saldo(acreditado.restar(importe));
    }

    public static Saldo para(String tipo, Dinero base) {
        if (tipo.isBlank()) {
            return new Saldo(Dinero.CERO);
        }
        return new Saldo(base);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Saldo comparado && Objects.equals(this.acreditado, comparado.acreditado);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.acreditado);
    }
}
