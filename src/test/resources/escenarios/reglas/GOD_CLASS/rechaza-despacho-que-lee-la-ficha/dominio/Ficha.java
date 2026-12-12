package com.empresa.proyecto.domain;

/** Los datos de un envío (con la deuda de exponerlos). */
public class Ficha {

    private final int peso;

    private final int alto;

    private final int ancho;

    private final int largo;

    private final int zona;

    private final int urgencia;

    public Ficha(int peso, int alto, int ancho, int largo, int zona, int urgencia) {
        this.peso = peso;
        this.alto = alto;
        this.ancho = ancho;
        this.largo = largo;
        this.zona = zona;
        this.urgencia = urgencia;
    }

    public int peso() {
        return peso;
    }

    public int alto() {
        return alto;
    }

    public int ancho() {
        return ancho;
    }

    public int largo() {
        return largo;
    }

    public int zona() {
        return zona;
    }

    public int urgencia() {
        return urgencia;
    }
}
