package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Fase {

    public static final Fase ABIERTA = new Fase(0);

    public static final Fase CERRADA = new Fase(1);

    public static final Fase ARCHIVADA = new Fase(2);

    private final int codigo;

    public Fase(int codigo) {
        if (!(codigo >= 0)) {
            throw new IllegalArgumentException("Fase: no se cumple codigo >= 0");
        }
        this.codigo = codigo;
    }

    public Dinero recargoPara(Dinero monto) {
        switch (codigo) {
            case 0:
                return Dinero.CERO;
            case 1:
                return monto;
            default:
                return monto.sumar(monto);
        }
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Fase comparada && Objects.equals(this.codigo, comparada.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.codigo);
    }
}
