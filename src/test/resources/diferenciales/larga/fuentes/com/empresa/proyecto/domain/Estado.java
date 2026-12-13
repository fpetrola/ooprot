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

    public boolean ancho() {
        Object valor = 1L + etapa;
        return valor.equals(2L);
    }

    public Dinero porEtapa(Dinero base) {
        Dinero monto = Dinero.CERO;
        for (int i = 0; i < etapa; i++) {
            if (i == 2) {
                break;
            }
            monto = monto.sumar(base);
        }
        return monto;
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
