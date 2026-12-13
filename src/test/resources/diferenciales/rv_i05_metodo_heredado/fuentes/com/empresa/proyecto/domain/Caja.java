package com.empresa.proyecto.domain;

/**
 * Base de las cajas.
 */
public class Caja {
    protected Dinero ajuste(Dinero importe) { return importe.sumar(importe); }
}
