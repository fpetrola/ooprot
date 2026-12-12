package com.empresa.proyecto.domain;

/** Paga un monto. */
public interface MedioDePago {

    Dinero pagar(Dinero monto);
}
