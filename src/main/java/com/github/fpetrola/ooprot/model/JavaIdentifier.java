package com.github.fpetrola.ooprot.model;

import javax.lang.model.SourceVersion;

/**
 * Un identificador Java simple, sin puntos, palabras reservadas ni caracteres de control o
 * ignorables (que Java admite dentro de un identificador y servirían para disfrazar un nombre).
 */
final class JavaIdentifier {

    private final String text;

    JavaIdentifier(String text, String what) {
        if (!isPlainIdentifier(text)) {
            throw new IllegalArgumentException(what + " no es un identificador Java simple: '" + printable(text) + "'");
        }
        this.text = text;
    }

    boolean startsWithUpperCase() {
        return Character.isUpperCase(text.codePointAt(0));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof JavaIdentifier that && text.equals(that.text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }

    private static boolean isPlainIdentifier(String text) {
        return SourceVersion.isIdentifier(text)
                && !SourceVersion.isKeyword(text, SourceVersion.latest())
                && text.codePoints().noneMatch(c -> Character.isISOControl(c) || Character.isIdentifierIgnorable(c));
    }

    private static String printable(String text) {
        StringBuilder printable = new StringBuilder();
        text.codePoints().forEach(c -> printable.append(Character.isISOControl(c) || Character.isIdentifierIgnorable(c)
                ? String.format("\\u%04x", c) : Character.toString(c)));
        return printable.toString();
    }
}
