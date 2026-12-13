package com.empresa.proyecto.domain;

import java.util.HashMap;
import java.util.Map;
/**
 * Guarda la tarifa de cada estado.
 */
public final class Tarifario {
    private final Map<Estado, Dinero> tarifas = new HashMap<>();
    public Dinero de(Estado estado, Dinero base) {
        tarifas.put(Estado.B, base.sumar(base));
        return tarifas.getOrDefault(estado, base);
    }
}
