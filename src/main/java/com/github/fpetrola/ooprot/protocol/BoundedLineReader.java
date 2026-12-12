package com.github.fpetrola.ooprot.protocol;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Lee líneas UTF-8 de una entrada sin acumular más de un tope de bytes por línea. Una línea que lo
 * supera se consume entera (para no desincronizar la entrada) pero se informa como excedida, sin texto.
 */
final class BoundedLineReader {

    private static final int END_OF_STREAM = -1;

    private final InputStream source;
    private final int maxLineBytes;

    BoundedLineReader(InputStream source, int maxLineBytes) {
        this.source = new BufferedInputStream(source);
        this.maxLineBytes = maxLineBytes;
    }

    /** Quien recibe cada línea leída. */
    interface LineHandler {

        void line(String text) throws IOException;

        void exceeded(long length) throws IOException;
    }

    /** Entrega cada línea al manejador hasta el fin de la entrada. */
    void readAll(LineHandler handler) throws IOException {
        for (int read = source.read(); read != END_OF_STREAM; read = source.read()) {
            readLineStartingWith(read, handler);
        }
    }

    private void readLineStartingWith(int first, LineHandler handler) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        long length = 0;
        int previous = END_OF_STREAM;
        for (int read = first; read != END_OF_STREAM && read != '\n'; read = source.read()) {
            length++;
            if (length <= maxLineBytes + 1L) {
                bytes.write(read);
            }
            previous = read;
        }
        long contentLength = previous == '\r' ? length - 1 : length;
        if (contentLength > maxLineBytes) {
            handler.exceeded(contentLength);
        } else {
            String text = bytes.toString(StandardCharsets.UTF_8);
            handler.line(previous == '\r' ? text.substring(0, text.length() - 1) : text);
        }
    }
}
