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
        if (etapa == 3) {
            throw new IllegalStateException("fin");
        }
        return new Estado(this.etapa + 1);
    }

    public Estado copia() {
        return new Estado(etapa);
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
