package com.empresa.proyecto.domain;

/** Cobra en el mostrador. */
public class Caja {

    private Monto cobrado = new Monto(0);

    public void cobrar(int monto) {
        sumar(redondeado(monto));
    }

    private int redondeado(int monto) {
        return monto - monto % 10;
    }

    private void sumar(int monto) {
        cobrado = cobrado.sumar(monto);
    }

    public boolean superaA(int tope) {
        return cobrado.supera(tope);
    }
}
