package com.github.fpetrola.ooprot.parser;

import java.util.Optional;

/**
 * Busca escapes Unicode en un texto con la regla de JLS §3.3: una barra invertida es elegible si la
 * precede una cantidad par de barras contiguas, y abre un escape si la siguen una o más {@code u}.
 * Se considera escape aunque no lleguen los cuatro dígitos hexadecimales (javac lo rechazaría igual).
 */
final class UnicodeEscapes {

    private final String text;

    UnicodeEscapes(String text) {
        this.text = text;
    }

    /** La posición de la barra del primer escape, o vacío si no hay. */
    Optional<Integer> firstPosition() {
        int precedingBackslashes = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (current == '\\') {
                if (precedingBackslashes % 2 == 0 && i + 1 < text.length() && text.charAt(i + 1) == 'u') {
                    return Optional.of(i);
                }
                precedingBackslashes++;
            } else {
                precedingBackslashes = 0;
            }
        }
        return Optional.empty();
    }
}
