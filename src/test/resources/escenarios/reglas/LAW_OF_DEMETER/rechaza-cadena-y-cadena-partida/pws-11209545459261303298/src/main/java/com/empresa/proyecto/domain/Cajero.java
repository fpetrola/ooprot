package com.empresa.proyecto.domain;

/**
 * Cobra los carritos de los clientes.
 */
public class Cajero {

    public java.util.List<Dinero> ordenados(java.util.List<Dinero> montos) {
        return montos.stream().sorted(java.util.Comparator.comparing(Dinero::monto)).toList();
    }

    public Dinero suma(java.util.List<Dinero> montos, Dinero cero) {
        return montos.stream().reduce(cero, Dinero::sumar);
    }
}
