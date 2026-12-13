package com.empresa.proyecto.domain;

/**
 * Sigue un trámite desde que se abre hasta que se archiva.
 */
public final class Tramite {

    private final Dinero arancel;

    private Fase fase = Fase.ABIERTA;

    public Tramite(Dinero arancel) {
        this.arancel = arancel;
    }

    public Dinero costoDeCierre(Dinero gastos) {
        return fase.recargoPara(arancel.sumar(gastos));
    }

    public Dinero costoDeReabrir(Dinero base) {
        if (fase == Fase.ARCHIVADA) {
            return base.sumar(arancel);
        }
        return base;
    }

    public void cerrar() {
        if (fase == Fase.ABIERTA) {
            fase = Fase.CERRADA;
        } else {
            throw new IllegalStateException("Solo se cierra un trámite abierto");
        }
    }

    public void archivar() {
        if (fase.equals(Fase.ARCHIVADA)) {
            return;
        }
        fase = Fase.ARCHIVADA;
    }
}
