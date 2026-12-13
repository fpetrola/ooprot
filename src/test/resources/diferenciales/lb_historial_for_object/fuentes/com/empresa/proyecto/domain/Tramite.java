package com.empresa.proyecto.domain;

import java.util.*;
import java.util.stream.*;

/**
 * Sigue el avance de una gestión.
 */
public final class Tramite {

    private final Cuenta cuenta;

    private final Dinero arancel;

    private Estado estado = Estado.A;

    private final List<Estado> historial = new ArrayList<>();

    public Tramite(Cuenta cuenta, Dinero arancel) {
        this.cuenta = cuenta;
        this.arancel = arancel;
    }

    public void avanzar() {
        historial.add(estado);
        estado = estado.siguiente();
    }

    public Dinero recargos() {
        Dinero total = Dinero.CERO;
        for (Estado pasado : historial) {
            total = total.sumar(pasado.recargo(arancel));
        }
        return total;
    }

    public boolean pasoPorElPrimero() {
        boolean paso = false;
        for (Object pasado : historial) {
            paso = paso || pasado.hashCode() == java.util.Objects.hash(0);
        }
        return paso;
    }

    public boolean sinHistoria() {
        return historial.isEmpty() && historial.size() == 0;
    }

}
