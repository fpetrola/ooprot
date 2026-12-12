package com.empresa.proyecto.domain;

/** Proveedor de datos: x() y coordY() son getters, moverX es setter, suma no es accesor. */
public class Punto {

    public static final Punto ORIGEN = new Punto(0, 0);

    int x;
    int y;

    public Punto(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int x() {
        return x;
    }

    public int coordY() {
        return y;
    }

    public void moverX(int nuevo) {
        this.x = nuevo;
    }

    public int suma() {
        return x + y;
    }
}
