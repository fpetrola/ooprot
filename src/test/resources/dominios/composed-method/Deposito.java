package com.empresa.proyecto.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Guarda las existencias de cada libro.
 */
public class Deposito {

    private final Map<Libro, Cantidad> existencias = new HashMap<>();

    private final List<Libro> faltantes = new ArrayList<>();

    public void reponer(Libro libro, Cantidad cantidad) {
        olvidarFaltante(libro);
        anotar(libro, cantidad);
    }

    public void retirar(Libro libro) {
        recordarFaltante(libro);
        existencias.remove(libro);
    }

    private void olvidarFaltante(Libro libro) {
        faltantes.remove(libro);
    }

    private void recordarFaltante(Libro libro) {
        faltantes.add(libro);
    }

    private void anotar(Libro libro, Cantidad cantidad) {
        existencias.put(libro, cantidad);
    }
}
