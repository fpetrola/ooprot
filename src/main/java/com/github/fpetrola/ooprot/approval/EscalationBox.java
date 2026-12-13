package com.github.fpetrola.ooprot.approval;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.github.fpetrola.ooprot.durability.DirectorySync;

import tools.jackson.databind.json.JsonMapper;

/**
 * Las escalaciones pendientes de revisión humana: un archivo JSON por escalación en
 * {@code .oop-protocol/escalations/<utc>-<opId>.json} con {@code opId}, {@code at}, {@code status: "pending"},
 * {@code reason} y {@code proposedChange} (plan §5.5). El servidor solo las crea; las revisa y las cierra un humano.
 * Cada archivo se escribe entero o no se escribe (temporal, {@code fsync}, renombre atómico, {@code fsync} del
 * directorio).
 */
public final class EscalationBox {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneOffset.UTC);

    private final Path directory;
    private final JsonMapper json = JsonMapper.builder().build();
    private final DirectorySync directorySync;

    public EscalationBox(Path directory) {
        this(directory, DirectorySync.FORCE);
    }

    EscalationBox(Path directory, DirectorySync directorySync) {
        this.directory = directory;
        this.directorySync = directorySync;
    }

    /** Deja la escalación pendiente y devuelve el nombre de su archivo dentro del directorio de escalaciones. */
    public String record(UUID opId, Instant at, String reason, String proposedChange) {
        String name = STAMP.format(at) + "-" + opId + ".json";
        Map<String, Object> escalation = new LinkedHashMap<>();
        escalation.put("opId", opId.toString());
        escalation.put("at", at.toString());
        escalation.put("status", "pending");
        escalation.put("reason", reason);
        escalation.put("proposedChange", proposedChange);
        byte[] content = (json.writerWithDefaultPrettyPrinter().writeValueAsString(escalation) + "\n")
                .getBytes(StandardCharsets.UTF_8);
        Path temporary = directory.resolve("." + name + ".tmp");
        try {
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                ByteBuffer bytes = ByteBuffer.wrap(content);
                while (bytes.hasRemaining()) {
                    channel.write(bytes);
                }
                channel.force(true);
            }
            Files.move(temporary, directory.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            directorySync.sync(directory);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // el temporal huérfano no afecta a las escalaciones; el error que importa es el original
            }
            throw new UncheckedIOException("No se pudo registrar la escalación en " + directory + ": " + e.getMessage(), e);
        }
        return name;
    }
}
