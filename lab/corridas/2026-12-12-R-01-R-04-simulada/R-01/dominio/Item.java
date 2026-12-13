package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Item {

    private final String isbn;

    private final int cantidad;

    public Item(String isbn, int cantidad) {
        if (!(cantidad > 0)) {
            throw new IllegalArgumentException("Item: no se cumple cantidad > 0");
        }
        this.isbn = isbn;
        this.cantidad = cantidad;
    }

    public Item conMas(int otra) {
        return new Item(isbn, cantidad + otra);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Item comparado && Objects.equals(this.isbn, comparado.isbn) && Objects.equals(this.cantidad, comparado.cantidad);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.isbn, this.cantidad);
    }
}
