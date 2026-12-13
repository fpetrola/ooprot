package com.empresa.proyecto.domain;

import java.util.*;
import java.util.stream.*;

public final class Estado {

    public static final Estado A = new Estado(0);

    public static final Estado B = new Estado(1);

    public static final Estado C = new Estado(2);

    public static final Estado D = new Estado(3);

    private final int etapa;

    public Estado(int etapa) {
        this.etapa = etapa;
    }

    public Estado siguiente() {
        return switch (etapa) {
            case 0 -> B;
            case 1 -> C;
            case 2 -> D;
            default -> throw new IllegalStateException("fin");
        };
    }

    public Dinero recargo(Dinero base) {
        Dinero monto = base;
        switch (etapa) {
            case 0:
                monto = monto.sumar(base);
            case 1:
                monto = monto.sumar(base);
                break;
            case 2:
                return Dinero.CERO;
            default:
        }
        return monto;
    }

    public Dinero enMedio(Dinero base) {
        Dinero monto = base;
        switch (etapa) {
            default:
                monto = monto.sumar(base);
            case 1:
                monto = monto.sumar(base);
                break;
            case 0:
        }
        return monto;
    }

    public void aplicar(Cuenta cuenta, Dinero cargo) {
        switch (etapa) {
            case 0, 1 -> cuenta.sumar(cargo);
            case 2 -> {
                cuenta.sumar(cargo);
                cuenta.sumar(cargo);
            }
            default -> {
            }
        }
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Estado comparado && Objects.equals(this.etapa, comparado.etapa);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.etapa);
    }
}
