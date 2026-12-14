package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Ofrece los recorridos de su red.
 */
public final class Empresa {

    private final List<Recorrido> recorridos;

    public Empresa(List<Recorrido> recorridos) {
        this.recorridos = recorridos;
    }

    public List<Recorrido> buscar(String origen, String destino) {
        List<Recorrido> encontrados = new ArrayList<>();
        for (Recorrido recorrido : recorridos) {
            if (recorrido.conecta(origen, destino)) {
                encontrados.add(recorrido);
            }
        }
        return encontrados;
    }
}
