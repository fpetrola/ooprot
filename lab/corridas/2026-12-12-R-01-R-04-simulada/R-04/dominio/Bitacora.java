package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Recuerda los ingresos de los compradores.
 */
public final class Bitacora {

    private final List<Comprador> ingresos = new ArrayList<>();

    public boolean estaLista() {
        return true;
    }
}
