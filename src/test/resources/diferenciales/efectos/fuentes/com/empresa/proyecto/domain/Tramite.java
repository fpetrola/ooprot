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

    public void registrar() {
        if (estado == Estado.A) {
            cuenta.sumar(arancel);
        } else if (estado != Estado.D) {
            cuenta.sumar(arancel);
            cuenta.sumar(arancel);
        }
    }

    public Dinero evaluarUno() {
        if (cuenta.cargar(arancel) && estado == Estado.B) {
            return arancel;
        }
        return Dinero.CERO;
    }

    public Dinero evaluarDos() {
        if (estado == Estado.B && cuenta.cargar(arancel)) {
            return arancel;
        }
        return Dinero.CERO;
    }

    public Dinero evaluarTres() {
        if (estado == Estado.B || cuenta.cargar(arancel)) {
            return arancel;
        }
        return Dinero.CERO;
    }

    public Dinero evaluarCuatro() {
        if (estado == Estado.B & cuenta.cargar(arancel)) {
            return arancel;
        }
        return Dinero.CERO;
    }

    public Dinero evaluarCinco() {
        if (cuenta.cargar(arancel) || estado == Estado.B) {
            return arancel;
        }
        return Dinero.CERO;
    }

    public Dinero temprano() {
        if (estado == Estado.D) {
            return Dinero.CERO;
        }
        cuenta.sumar(arancel);
        if (estado == Estado.A) {
            return arancel;
        }
        return arancel.sumar(arancel);
    }

    public void cerrar() {
        if (estado == Estado.D) {
            throw new IllegalStateException("ya cerrado");
        }
        if (estado == Estado.A) {
            throw new IllegalArgumentException("sin iniciar");
        }
        cuenta.sumar(arancel);
        estado = Estado.D;
    }

}
