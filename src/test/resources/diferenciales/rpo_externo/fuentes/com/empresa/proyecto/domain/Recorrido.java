package com.empresa.proyecto.domain;

import java.util.List;

/**
 * Une ciudades a través de paradas.
 */
public final class Recorrido {

    private final List<Parada> paradas;

    public Recorrido(List<Parada> paradas) {
        this.paradas = paradas;
    }

    public boolean conecta(String origen, String destino) {
        int desde = indiceDe(origen);
        int hasta = indiceDe(destino);
        return desde >= 0 && hasta > desde;
    }

    public int kilometrosEntre(String origen, String destino) {
        if (!conecta(origen, destino)) {
            throw new IllegalArgumentException("El recorrido no va de " + origen + " a " + destino);
        }
        return paradas.get(indiceDe(origen)).kilometrosHasta(paradas.get(indiceDe(destino)));
    }

    public boolean pasaPorLaCapital() {
        return indiceDe("Buenos Aires") >= 0;
    }

    private int indiceDe(String ciudad) {
        int indice = 0;
        for (Parada parada : paradas) {
            if (parada.estaEn(ciudad)) {
                return indice;
            }
            indice++;
        }
        return -1;
    }
}
