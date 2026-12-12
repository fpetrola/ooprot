package com.empresa.proyecto.domain;

/**
 * TCC = 1/3: de los pares (uno, dos), (uno, tres), (dos, tres) solo (uno, dos) comparte {@code a}.
 * {@code tres} declara una variable local que se llama como el atributo {@code a}: no cuenta.
 * El constructor y el método estático no entran en TCC.
 */
public class Tercio {

    private int a;
    private int b;

    public Tercio(int a) {
        this.a = a;
    }

    public int uno() {
        return a + 1;
    }

    public int dos(Tercio otro) {
        return otro.a;
    }

    public int tres() {
        int a = 3;
        return a + b;
    }

    public static int estatico() {
        return 0;
    }
}
