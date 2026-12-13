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

    public boolean coincide(Object uno, Object otro) {
        total = total.sumar(total);
        return uno.equals(otro);
    }

}
