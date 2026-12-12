package com.empresa.proyecto.domain;

/** Los datos heredados no son ajenos: ATFD 0; LAA de usarHerencia = 1 (base, directo y por accesor). */
public class Hijo extends Padre {

    public int usarHerencia() {
        return base + this.base + base();
    }
}
