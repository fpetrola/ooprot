package com.empresa.proyecto.domain;

/**
 * Record: los componentes son atributos. WMC 1; WOC 1/3 (largo es funcional; los accesores implícitos
 * desde() y hasta() son miembros públicos no funcionales); LAA de largo = 1.
 */
public record Rango(int desde, int hasta) {

    public int largo() {
        return hasta - desde;
    }
}
