package com.empresa.proyecto.domain;

/**
 * Paga una sola vez con el monto que se regalo.
 */
public final class ValeDeRegalo implements MedioDePago {

    private final Dinero disponible;

    private UsoDeVale uso = new ValeSinUsar();

    public ValeDeRegalo(Dinero disponible) {
        this.disponible = disponible;
    }

    @Override
    public void pagar(Dinero importe) {
        uso = uso.usar(disponible, importe);
    }
}
