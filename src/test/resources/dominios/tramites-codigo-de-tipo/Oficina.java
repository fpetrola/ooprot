package com.empresa.proyecto.domain;

/**
 * Atiende los trámites de una ventanilla.
 */
public final class Oficina {

    private final Dinero arancel;

    public Oficina(Dinero arancel) {
        this.arancel = arancel;
    }

    public Tramite abrir() {
        return new Tramite(arancel);
    }

    public Dinero tarifaDeArchivo() {
        return Fase.ARCHIVADA.recargoPara(arancel);
    }
}
