package com.empresa.proyecto.domain;

/**
 * TCC = 1 (3/3): {@code tres} no toca {@code a} directamente pero llama a un privado que sí, así
 * que está conectado con {@code uno} y {@code dos}. El privado no entra en los pares.
 */
public class Cohesiva {

    private int a;
    private int b;

    public int uno() {
        return a;
    }

    public void dos() {
        this.a = b;
    }

    public int tres() {
        return ayuda() * 2;
    }

    private int ayuda() {
        return a;
    }
}
