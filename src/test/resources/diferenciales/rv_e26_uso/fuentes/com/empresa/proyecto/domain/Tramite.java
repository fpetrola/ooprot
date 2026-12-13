package com.empresa.proyecto.domain;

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

    public Dinero costo() {
        switch (estado) {
            case A:
                return arancel;
            case B:
            case C:
                return arancel.sumar(arancel);
            default:
                return arancel.sumar(arancel).sumar(arancel);
        }
    }

    public void reabrir() {
        estado = switch (estado) {
            case D -> Estado.A;
            default -> estado;
        };
    }

    public boolean enRevision() { return java.util.Optional.of(estado).filter(uno -> uno == Estado.B).isPresent(); }
}
