package com.empresa.proyecto.domain;

import java.util.*;

/**
 * Acumula los cargos de un trámite.
 */
public final class Cuenta {

    private Dinero total = Dinero.CERO;

    public void sumar(Dinero cargo) {
        total = total.sumar(cargo);
    }

    public boolean cargar(Dinero cargo) {
        total = total.sumar(cargo);
        return total.cubre(cargo.sumar(cargo));
    }

    public boolean llegaA(Dinero importe) {
        return total.cubre(importe);
    }

    private final List<Estado> fases = new ArrayList<>();

    public boolean anotar(Estado fase) {
        fases.add(fase);
        return new HashSet<>(fases).size() < fases.size();
    }

}
