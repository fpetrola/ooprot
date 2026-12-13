package com.empresa.proyecto.domain;

import java.util.List;
import java.util.ArrayList;

/**
 * Recuerda a los socios de la librería.
 */
public final class Padron {

    private final List<Socio> socios = new ArrayList<>();

    public void inscribir(Socio socio) {
        socios.add(socio);
    }

    public long contar(NombreDeUsuario nombreDeUsuario) {
        return socios.stream().filter(s -> s.seLlama(nombreDeUsuario)).count();
    }

    public void venderPorClave(String usuario, String clave, Libro libro) {
        for (Socio socio : socios) {
            if (!socio.tieneCredencial(usuario, clave)) {
                continue;
            }
            socio.comprar(libro);
        }
    }
}
