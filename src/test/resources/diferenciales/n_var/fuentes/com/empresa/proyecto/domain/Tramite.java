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

    public boolean mismoVar(Tramite otro) {
        var mio = estado;
        var suyo = otro.estado;
        Set<Object> vistos = new HashSet<>();
        vistos.add(mio);
        vistos.add(suyo);
        return vistos.size() == 1;
    }

}
