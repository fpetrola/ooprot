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

    public Dinero caida() {
        Dinero total = arancel;
        switch (estado) {
            case A:
                total = total.sumar(arancel);
            case B:
                total = total.sumar(arancel);
                break;
            default:
                total = total.sumar(total);
            case D:
                total = total.sumar(total).sumar(arancel);
        }
        switch (estado) {
            case C -> total = total.sumar(arancel);
            case Estado.D -> total = Dinero.CERO;
        }
        return total;
    }
}
