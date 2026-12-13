package com.empresa.proyecto.domain;

/**
 * La clase de un medio de pago.
 */
public record Categoria(int codigo) {

    public static final Categoria TARJETA = new Categoria(1);

    public static final Categoria EFECTIVO = new Categoria(2);

    public static final Categoria OTRA = new Categoria(3);
}
