package com.empresa.proyecto.domain;

/** WOC = 2/2 = 1: los dos métodos públicos son funcionales (un setter que no asigna su parámetro no es setter). */
public class Funcional {

    private int valor;

    public int siguiente() {
        return valor + 1;
    }

    public void reiniciar(int ignorado) {
        valor = 0;
    }
}
