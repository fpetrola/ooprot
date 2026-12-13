package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Credencial {

    private final String usuario;

    private final String clave;

    public Credencial(String usuario, String clave) {
        if (!(!usuario.isBlank())) {
            throw new IllegalArgumentException("Credencial: no se cumple !usuario.isBlank()");
        }
        this.usuario = usuario;
        this.clave = clave;
    }

    public boolean esFuerte() {
        return clave.length() >= 8 && !clave.equals(usuario);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Credencial comparado && Objects.equals(this.usuario, comparado.usuario) && Objects.equals(this.clave, comparado.clave);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.usuario, this.clave);
    }
}
