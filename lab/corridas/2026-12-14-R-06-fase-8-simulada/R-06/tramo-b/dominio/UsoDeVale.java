package com.empresa.proyecto.domain;

/**
 * Sabe si un vale todavia se puede usar.
 */
public interface UsoDeVale {

    UsoDeVale usar(Dinero monto, Dinero importe);
}
