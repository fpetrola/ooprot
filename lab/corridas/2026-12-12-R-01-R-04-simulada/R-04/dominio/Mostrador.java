package com.empresa.proyecto.domain;

import java.util.Map;
import java.util.HashMap;

/**
 * Deja entrar a los compradores registrados.
 */
public final class Mostrador {

    private final Map<NombreDeUsuario, Comprador> compradores = new HashMap<>();

    public void inscribir(NombreDeUsuario nombreDeUsuario, Comprador comprador) {
        compradores.put(nombreDeUsuario, comprador);
    }

    public Comprador ingresar(NombreDeUsuario nombreDeUsuario, String clave) {
        Comprador comprador = compradores.get(nombreDeUsuario);
        if (comprador == null || !comprador.admite(clave)) {
            throw new IllegalArgumentException("Usuario o clave incorrectos");
        }
        return comprador;
    }
}
