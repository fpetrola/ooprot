package com.empresa.proyecto.domain;

/**
 * Ejecuta las instrucciones del programa.
 */
public final class Cpu {

    private Registro elegido = Registro.A;

    public void elegir(Registro registro) {
        elegido = registro;
    }

    public void elegirC() {
        elegir(Registro.C);
    }

    public void elegirD() {
        elegir(Registro.D);
    }

    public boolean eligio(Registro registro) {
        return elegido.equals(registro);
    }
}
