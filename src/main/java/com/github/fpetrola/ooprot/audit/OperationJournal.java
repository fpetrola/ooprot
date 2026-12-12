package com.github.fpetrola.ooprot.audit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import tools.jackson.databind.json.JsonMapper;

/**
 * La bitácora de operaciones de escritura: JSONL append-only en {@code .oop-protocol/audit.jsonl}.
 * Cada operación aplicada o rechazada agrega una línea; las consultas no escriben aquí. Es la
 * materia prima del laboratorio. El encadenado por hash llega con la Fase 11.
 */
public final class OperationJournal {

    private final Path file;
    private final JsonMapper json;

    public OperationJournal(Path file) {
        this.file = file;
        this.json = JsonMapper.builder().build();
    }

    /** Agrega la entrada como una línea y la lleva a disco antes de volver. */
    public void append(JournalEntry entry) {
        byte[] line = (json.writeValueAsString(entry.asJsonObject()) + "\n").getBytes(StandardCharsets.UTF_8);
        try {
            Files.createDirectories(file.getParent());
            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND)) {
                ByteBuffer bytes = ByteBuffer.wrap(line);
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo escribir la bitácora " + file + ": " + e.getMessage(), e);
        }
    }
}
