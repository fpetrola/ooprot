package com.empresa.proyecto.domain;

/** WOC = 1/3: un getter, un setter y un método funcional; el privado no es miembro público. */
public class Mixta {

    private int valor;

    public int valor() {
        return valor;
    }

    public void cambiar(int valor) {
        this.valor = valor;
    }

    public void duplicar() {
        valor = valor * 2;
    }

    private void interno() {
        valor = 0;
    }
}
