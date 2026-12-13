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

    public Tramite(Cuenta cuenta, Dinero arancel) {
        this.cuenta = cuenta;
        this.arancel = arancel;
    }

    public void avanzar() {
        estado = estado.siguiente();
    }

    public Dinero recargo() {
        return estado.recargo(arancel);
    }

    public Dinero enMedio() {
        return estado.enMedio(arancel);
    }

    public void aplicar() {
        estado.aplicar(cuenta, arancel);
    }

}
