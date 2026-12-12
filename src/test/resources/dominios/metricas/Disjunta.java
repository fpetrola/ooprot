package com.empresa.proyecto.domain;

/** TCC = 0/1 = 0: los dos métodos visibles no comparten atributos. */
public class Disjunta {

    private int a;
    private int b;

    public void usarA() {
        a++;
    }

    public void usarB() {
        b++;
    }
}
