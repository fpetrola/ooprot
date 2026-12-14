package com.empresa.proyecto.domain;

/**
 * Ejecuta las instrucciones del programa con sus registros.
 */
public final class Cpu {

    private Octeto a;
    private Octeto b;

    public Cpu(Octeto a, Octeto b) {
        this.a = a;
        this.b = b;
    }

    public void incrementarA() {
        a = a.siguiente();
    }

    public void incrementarB() {
        b = b.siguiente();
    }

    public boolean aEsCero(boolean esperado) {
        return a.esCero() == esperado;
    }
}
