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

    public boolean temprano() {
        return etapa < 2;
    }

    public Dinero costo(Dinero b) {
        return etapa == 0 ? b : etapa >= 2 ? (etapa == 3 ? Dinero.CERO : b.sumar(b)) : b.sumar(b).sumar(b);
    }

    public boolean entre(Estado desde, Estado hasta) {
        return desde.etapa <= etapa && etapa <= hasta.etapa;
    }

    public boolean raro() {
        return etapa + 2147483647 > 0;
    }

    public boolean raro2() {
        return etapa * 1500000000 > 0;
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
