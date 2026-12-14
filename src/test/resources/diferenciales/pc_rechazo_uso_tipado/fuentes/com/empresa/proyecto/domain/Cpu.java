package com.empresa.proyecto.domain;

/**
 * Ejecuta las instrucciones del programa.
 */
public final class Cpu {

    private int a;
    private int b;
    private int pc;

    public void loadImmediate(Register register) {
        pc = pc + 1;
        if (register.isFirst()) {
            a = pc * 10;
        } else {
            b = pc * 100;
        }
    }

    public String state() {
        return a + " " + b + " " + pc;
    }
}
