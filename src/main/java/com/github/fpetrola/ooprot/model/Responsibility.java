package com.github.fpetrola.ooprot.model;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La responsabilidad de un concepto: la primera oración del Javadoc de su clase (D-005). Los
 * espacios y saltos de línea se colapsan. Una oración termina en un punto seguido de un espacio o
 * del final del texto ({@code 1.5} no corta). Sin Javadoc, la responsabilidad es vacía.
 */
public final class Responsibility {

    private static final Pattern FIRST_SENTENCE = Pattern.compile("^.*?\\.(?=\\s|$)");

    private final String sentence;

    private Responsibility(String sentence) {
        this.sentence = sentence;
    }

    /** La responsabilidad que declara un texto de Javadoc (su descripción, sin etiquetas). */
    public static Responsibility from(String javadocDescription) {
        String collapsed = javadocDescription.strip().replaceAll("\\s+", " ");
        Matcher first = FIRST_SENTENCE.matcher(collapsed);
        return new Responsibility(first.find() ? first.group() : collapsed);
    }

    public static Responsibility none() {
        return new Responsibility("");
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Responsibility that && sentence.equals(that.sentence);
    }

    @Override
    public int hashCode() {
        return sentence.hashCode();
    }

    @Override
    public String toString() {
        return sentence;
    }
}
