package com.empresa.proyecto.domain;

/**
 * WOC = 0/4 = 0: miembros públicos = getValor, setValor, darValor (getter disfrazado) y el campo
 * público visible; ninguno es funcional. La constante pública no cuenta.
 */
public class Bolsa {

    public static final int MAXIMO = 10;

    public int visible;

    private int valor;

    public int getValor() {
        return valor;
    }

    public void setValor(int nuevo) {
        this.valor = nuevo;
    }

    public int darValor() {
        return this.valor;
    }
}
