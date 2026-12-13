package com.empresa.proyecto.domain;

/** Cobra los carritos de la librería. */
public class Cajero {

    private final Dinero cobrado;

    public Cajero(Dinero cobrado) {
        this.cobrado = cobrado;
    }

    public boolean cobro(Dinero monto) {
        return cobrado.equals(monto);
    }
}
