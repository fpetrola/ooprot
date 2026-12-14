package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Arma los recorridos de la empresa.
 */
public final class Red {

    private final List<Recorrido> recorridos = new ArrayList<>();

    public Recorrido abrirTroncal(int largo) {
        Recorrido troncal = new Recorrido(List.of(new Parada(" Buenos Aires", 0), new Parada("Rosario ", largo / 2), new Parada("Cordoba", largo)));
        recorridos.add(troncal);
        return troncal;
    }
}
