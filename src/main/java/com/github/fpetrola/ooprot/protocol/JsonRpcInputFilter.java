package com.github.fpetrola.ooprot.protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;

/**
 * Se interpone entre la entrada real y el transporte stdio del SDK. Deja pasar solo las líneas que
 * son mensajes JSON-RPC y descarta el resto (registrándolo en stderr): el SDK 2.2.1 deja de leer
 * para siempre ante una línea que no puede deserializar. El fin de la sesión lo marca el fin real
 * de la entrada, no que el SDK siga leyendo (DECISIONS D-017).
 */
final class JsonRpcInputFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(JsonRpcInputFilter.class);
    private static final int PIPE_BUFFER = 64 * 1024;
    private static final int LOGGED_PREFIX = 200;

    private final InputStream source;
    private final McpJsonMapper jsonMapper;
    private final PipedInputStream filtered;
    private final PipedOutputStream forwarded;

    JsonRpcInputFilter(InputStream source, McpJsonMapper jsonMapper) {
        this.source = source;
        this.jsonMapper = jsonMapper;
        this.filtered = new PipedInputStream(PIPE_BUFFER);
        try {
            this.forwarded = new PipedOutputStream(filtered);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** La entrada que lee el transporte del SDK: solo mensajes JSON-RPC, uno por línea. */
    InputStream filtered() {
        return filtered;
    }

    /** Reenvía los mensajes válidos hasta que la entrada real termina; entonces cierra la entrada filtrada. */
    void forwardUntilEnd() {
        try (OutputStream out = forwarded;
                BufferedReader lines = new BufferedReader(new InputStreamReader(source, StandardCharsets.UTF_8))) {
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                forwardIfMessage(line, out);
            }
        } catch (IOException e) {
            LOGGER.warn("La entrada del protocolo terminó con un error: {}", e.getMessage());
        }
    }

    private void forwardIfMessage(String line, OutputStream out) throws IOException {
        if (isJsonRpcMessage(line)) {
            out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        } else {
            LOGGER.warn("Línea descartada: no es un mensaje JSON-RPC: {}", abbreviated(line));
        }
    }

    private boolean isJsonRpcMessage(String line) {
        if (line.isBlank()) {
            return false;
        }
        try {
            McpSchema.deserializeJsonRpcMessage(jsonMapper, line);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static String abbreviated(String line) {
        return line.length() <= LOGGED_PREFIX ? line : line.substring(0, LOGGED_PREFIX) + "...";
    }
}
