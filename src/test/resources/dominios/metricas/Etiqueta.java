package com.empresa.proyecto.domain;

/** Otro proveedor de datos. */
public class Etiqueta {

    private final String texto;

    public Etiqueta(String texto) {
        this.texto = texto;
    }

    public String texto() {
        return texto;
    }
}
