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

    public Dinero cobrar() {
        return estado.temprano() ? arancel : arancel.sumar(arancel);
    }

    public Dinero costo() {
        return estado.costo(arancel);
    }

    public boolean enMedio() {
        return estado.entre(Estado.B, Estado.C);
    }

    public boolean raro() {
        return estado.raro();
    }

    public boolean raro2() {
        return estado.raro2();
    }

}
