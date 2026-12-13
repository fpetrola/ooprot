package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Anota los cobros.
 */
public final class Registro {

    private final List<Dinero> cobros = new ArrayList<>();

    public void anotar(Dinero cobro) {
        cobros.add(cobro);
    }

    public Dinero total() {
        Dinero total = Dinero.CERO;
        for (Dinero cobro : cobros) {
            total = total.sumar(cobro);
        }
        return total;
    }
}
