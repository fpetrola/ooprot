package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Moneda {

    private final String codigo;

    public Moneda(String codigo) {
        if (!(codigo.length() == 3)) {
            throw new IllegalArgumentException("Moneda: no se cumple codigo.length() == 3");
        }
        this.codigo = codigo;
    }

    public String simboloCon(String monto) {
        return codigo + " " + monto;
    }

    public static Moneda desde(String texto) {
        if (texto.equals("$")) {
            return new Moneda("ARS");
        }
        if (texto.equals("U$S")) {
            return new Moneda("USD");
        }
        return new Moneda(texto);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Moneda comparado && Objects.equals(this.codigo, comparado.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.codigo);
    }
}
