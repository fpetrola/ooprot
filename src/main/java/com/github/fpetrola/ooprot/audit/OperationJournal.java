package com.github.fpetrola.ooprot.audit;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;

import com.github.fpetrola.ooprot.durability.DirectorySync;

import tools.jackson.databind.json.JsonMapper;

/**
 * La bitácora de operaciones de escritura: JSONL append-only en {@code .oop-protocol/audit.jsonl}.
 * Cada operación aplicada o rechazada agrega una línea; las consultas no escriben aquí. Es la
 * materia prima del laboratorio, y de ella sale la {@link Session}. El encadenado por hash llega con la Fase 11.
 *
 * <p>Cada línea se fuerza a disco antes de volver. Si la línea creó el archivo (o su directorio),
 * también se fuerza el directorio que lo contiene: si no, un corte de energía podría perder el
 * archivo entero aunque su contenido estuviera en disco (D-040).
 */
public final class OperationJournal {

    private final Path file;
    private final JsonMapper json;
    private final DirectorySync directorySync;
    private final Session session;

    /** La bitácora del archivo dado, con la sesión que dejó (reconstruida leyéndola entera, Fase 5). */
    public OperationJournal(Path file) {
        this(file, DirectorySync.FORCE);
    }

    OperationJournal(Path file, DirectorySync directorySync) {
        this.file = file;
        this.json = JsonMapper.builder().build();
        this.directorySync = directorySync;
        this.session = Session.rebuiltFrom(file, json);
    }

    /** La sesión de trabajo que lleva esta bitácora: se actualiza con cada línea que se agrega. */
    public Session session() {
        return session;
    }

    /** Agrega la entrada como una línea, la lleva a disco antes de volver y actualiza la sesión. */
    public synchronized void append(JournalEntry entry) {
        appendLine(entry.asJsonObject());
    }

    /**
     * Agrega una línea ya armada: la reconciliación del humano ({@code acceptTree}, D-167), que viene de la CLI y no
     * de una operación. Se lleva a disco como cualquier otra.
     */
    public synchronized void appendLine(Map<String, Object> object) {
        byte[] line = (json.writeValueAsString(object) + "\n").getBytes(StandardCharsets.UTF_8);
        try {
            Path directory = file.getParent();
            boolean newDirectory = !Files.isDirectory(directory);
            boolean newFile = newDirectory || !Files.exists(file);
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                    StandardOpenOption.APPEND)) {
                ByteBuffer bytes = ByteBuffer.wrap(line);
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
            if (newFile) {
                directorySync.sync(directory);
            }
            if (newDirectory) {
                directorySync.sync(directory.getParent());
            }
            session.record(object);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo escribir la bitácora " + file + ": " + e.getMessage(), e);
        }
    }
}
