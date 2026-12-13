package com.empresa.proyecto.domain;

/**
 * Cobra las compras.
 */
public final class Cajero {

    private final Dinero comision;

    private final Registro registro;

    public Cajero(Dinero comision, Registro registro) {
        this.comision = comision;
        this.registro = registro;
    }

    public void registrar(MedioDePago medio, Dinero importe) {
        switch (medio) {
            case Tarjeta tarjeta -> registro.anotar(tarjeta.conRecargo(importe));
            case Transferencia transferencia -> {
                registro.anotar(importe);
                registro.anotar(comision);
            }
            case MedioDePago otro -> registro.anotar(importe);
        }
    }

}
