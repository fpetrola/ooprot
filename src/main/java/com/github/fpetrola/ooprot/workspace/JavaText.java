package com.github.fpetrola.ooprot.workspace;

/**
 * Un fuente Java visto como texto, con lo que es código separado de comentarios, cadenas, caracteres y
 * bloques de texto: para contar llaves y reemplazar identificadores sin tocar lo que no es código.
 */
final class JavaText {

    private final String text;
    private final boolean[] code;

    JavaText(String text) {
        this.text = text;
        this.code = new boolean[text.length()];
        markCode();
    }

    boolean isCode(int index) {
        return index >= 0 && index < code.length && code[index];
    }

    /** La llave que cierra la que abre en {@code open}, o -1. */
    int matchingBrace(int open) {
        int depth = 0;
        for (int index = open; index < text.length(); index++) {
            if (!code[index]) {
                continue;
            }
            char character = text.charAt(index);
            if (character == '{') {
                depth++;
            } else if (character == '}' && --depth == 0) {
                return index;
            }
        }
        return -1;
    }

    /** La llave que abre el bloque más interno que contiene la posición, o -1. */
    int enclosingOpen(int position) {
        int depth = 0;
        for (int index = position - 1; index >= 0; index--) {
            if (!code[index]) {
                continue;
            }
            char character = text.charAt(index);
            if (character == '}') {
                depth++;
            } else if (character == '{' && depth-- == 0) {
                return index;
            }
        }
        return -1;
    }

    /** La llave que abre el bloque de nivel 1 (el cuerpo de un tipo de primer nivel) que contiene la posición. */
    int outermostOpen(int position) {
        int open = enclosingOpen(position);
        while (open >= 0 && enclosingOpen(open) >= 0) {
            open = enclosingOpen(open);
        }
        return open;
    }

    /** El texto con cada aparición del identificador como código (no precedida por un punto) reemplazada. */
    String replacingIdentifier(int from, int to, String identifier, String replacement) {
        StringBuilder result = new StringBuilder();
        int index = from;
        while (index < to) {
            boolean starts = code[index] && text.startsWith(identifier, index)
                    && (index == 0 || !Character.isJavaIdentifierPart(text.charAt(index - 1)) && text.charAt(index - 1) != '.')
                    && (index + identifier.length() >= text.length()
                            || !Character.isJavaIdentifierPart(text.charAt(index + identifier.length())));
            if (starts && index + identifier.length() <= to) {
                result.append(replacement);
                index += identifier.length();
            } else {
                result.append(text.charAt(index++));
            }
        }
        return result.toString();
    }

    private void markCode() {
        int index = 0;
        while (index < text.length()) {
            if (text.startsWith("//", index)) {
                index = skipTo(index, "\n", 0);
            } else if (text.startsWith("/*", index)) {
                index = skipTo(index + 2, "*/", 2);
            } else if (text.startsWith("\"\"\"", index)) {
                index = skipQuoted(index + 3, "\"\"\"");
            } else if (text.charAt(index) == '"') {
                index = skipQuoted(index + 1, "\"");
            } else if (text.charAt(index) == '\'') {
                index = skipQuoted(index + 1, "'");
            } else {
                code[index++] = true;
            }
        }
    }

    private int skipTo(int from, String end, int endLength) {
        int found = text.indexOf(end, from);
        return found < 0 ? text.length() : found + endLength;
    }

    private int skipQuoted(int from, String quote) {
        int index = from;
        while (index < text.length()) {
            if (text.charAt(index) == '\\') {
                index += 2;
            } else if (text.startsWith(quote, index)) {
                return index + quote.length();
            } else {
                index++;
            }
        }
        return text.length();
    }
}
