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

    public Dinero conRecargo(Dinero etapa) {
        return this.etapa == 0 ? etapa : etapa.sumar(etapa);
    }

    public Dinero conLocal(Dinero base) {
        Dinero B = base.sumar(base);
        return etapa == 1 ? B : base;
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
