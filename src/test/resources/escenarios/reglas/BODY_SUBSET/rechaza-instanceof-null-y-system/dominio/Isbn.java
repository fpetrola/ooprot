package com.empresa.proyecto.domain;

public final class Isbn {

    private final String codigo;

    public Isbn(String codigo) {
        this.codigo = codigo;
    }

    public boolean esDeEditorial(int prefijo) {
        return codigo.startsWith(String.valueOf(prefijo));
    }

    @Override
    public boolean equals(Object otro) {
        return otro instanceof Isbn isbn && isbn.codigo.equals(codigo);
    }

    @Override
    public int hashCode() {
        return codigo.hashCode();
    }
}
