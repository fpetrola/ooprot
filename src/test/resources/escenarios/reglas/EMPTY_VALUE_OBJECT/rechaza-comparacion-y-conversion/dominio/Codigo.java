package com.empresa.proyecto.domain;

public final class Codigo {

    private final String valor;

    public Codigo(String valor) {
        this.valor = valor;
    }

    public String valor() {
        return valor;
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof Codigo codigo && codigo.valor.equals(valor);
    }

    @Override
    public int hashCode() {
        return valor.hashCode();
    }
}
