package com.empresa.proyecto.domain;

import java.util.Objects;

public final class Ciudad {

    private final String nombre;

    public Ciudad(String nombre) {
        if (!(nombre != null && !nombre.isBlank())) {
            throw new IllegalArgumentException("Ciudad: no se cumple nombre != null && !nombre.isBlank()");
        }
        this.nombre = nombre;
    }

    public Parada ubicarEn(int kilometro) {
        return new Parada(nombre, kilometro);
    }

    public boolean reconoce(String texto) {
        return texto != null && normalizar(nombre).equals(normalizar(texto));
    }

    public boolean esLaMisma(Ciudad otra) {
        return reconoce(otra.nombre);
    }

    public boolean esIgual(Ciudad otra) {
        return nombre.equals(otra.nombre);
    }

    private String normalizar(String texto) {
        String conMarcas = "áàäâéèëêíìïîóòöôúùüûñç";
        String sinMarcas = "aaaaeeeeiiiioooouuuunc";
        StringBuilder limpio = new StringBuilder();
        for (char letra : texto.trim().replaceAll("\\s+", " ").toLowerCase().toCharArray()) {
            int posicion = conMarcas.indexOf(letra);
            limpio.append(posicion >= 0 ? sinMarcas.charAt(posicion) : letra);
        }
        return limpio.toString();
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Ciudad comparado && Objects.equals(this.nombre, comparado.nombre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.nombre);
    }
}
