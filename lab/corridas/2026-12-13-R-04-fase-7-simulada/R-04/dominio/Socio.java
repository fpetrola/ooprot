package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Compra libros en la librería con su nombre de usuario.
 */
public final class Socio {

    private final NombreDeUsuario nombre;

    private final Credencial credencial;

    private final List<Libro> compras = new ArrayList<>();

    public Socio(NombreDeUsuario nombre, Credencial credencial) {
        this.nombre = nombre;
        this.credencial = credencial;
    }

    public void comprar(Libro libro) {
        compras.add(libro);
    }

    public boolean seLlama(NombreDeUsuario otro) {
        return nombre.equals(otro);
    }

    public boolean tieneCredencial(String usuario, String clave) {
        return credencial.equals(new Credencial(usuario, clave));
    }
}
