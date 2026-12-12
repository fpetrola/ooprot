package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Cantidad {

    private final int unidades;

    public Cantidad(int unidades) {
        if (!(unidades > 0)) {
            throw new IllegalArgumentException("Cantidad: no se cumple unidades > 0");
        }
        this.unidades = unidades;
    }

    public Dinero totalPara(Dinero precio) {
        Dinero total = Dinero.CERO;
        for (int vez = 0; vez < unidades; vez++) {
            total = total.sumar(precio);
        }
        return total;
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Cantidad comparado && Objects.equals(this.unidades, comparado.unidades);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.unidades);
    }
}
