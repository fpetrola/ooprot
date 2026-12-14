package com.empresa.proyecto.domain;

import java.util.List;

/**
 * Conoce los ajustes que se aplican en la caja.
 */
public final class Caja {

    public List<Ajuste> ajustes() {
        return List.of(new RecargoFinDeSemana(), new BonificacionJubilado());
    }
}
