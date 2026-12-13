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

    public void pagar(Dinero pago) {
        if (pago.cubre(arancel)) {
            estado = estado.avanzarA(Estado.B);
            return;
        }
        cuenta.sumar(pago);
    }

}
