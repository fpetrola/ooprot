package com.empresa.proyecto.domain;

/**
 * Ejecuta las instrucciones del programa.
 */
public final class Cpu {

    private int a;
    private int b;

    public void loadAImmediate() {
        a = a + 1;
    }

    public void loadBImmediate() {
        b = b + 1;
    }

    public String state() {
        return a + " " + b;
    }
}
