package com.github.fpetrola.ooprot.workspace;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.github.fpetrola.ooprot.durability.DirectorySync;

/**
 * Escribe un {@link ChangeSet} todo o nada: cada contenido nuevo va primero a un temporal en el
 * mismo directorio (con {@code fsync}); después cada destino se respalda y se reemplaza con un
 * renombre atómico. Si algo falla a mitad, o falla el paso final (la bitácora), se restauran los
 * destinos ya tocados desde su respaldo y se borran los temporales y los directorios creados. Si
 * una restauración falla, su respaldo se conserva y el error nombra dónde quedó.
 *
 * <p>Antes del paso final se hace {@code fsync} de cada directorio tocado (y del padre de cada
 * directorio creado), para que los renombres lleguen a disco antes que la línea de la bitácora (D-040).
 */
final class AtomicWriter {

    /** Renombre atómico de un archivo sobre otro (también al restaurar). Se sustituye en tests para inyectar fallos. */
    @FunctionalInterface
    interface Mover {
        void move(Path source, Path target) throws IOException;
    }

    /** Copia de un destino a su respaldo. Se sustituye en tests para inyectar fallos. */
    @FunctionalInterface
    interface Copier {
        void copy(Path source, Path target) throws IOException;
    }

    /** Lo que un {@link FileChange} le pide a la escritura en curso. */
    interface Staging {

        void stage(Path file, String content);

        void replace(Path file);

        void remove(Path file);
    }

    private static final Mover ATOMIC_RENAME = (source, target) ->
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

    private static final Copier COPY_WITH_ATTRIBUTES = (source, target) ->
            Files.copy(source, target, StandardCopyOption.COPY_ATTRIBUTES);

    private final Path root;
    private final Mover mover;
    private final Copier copier;
    private final DirectorySync directorySync;

    AtomicWriter(Path root) {
        this(root, ATOMIC_RENAME);
    }

    AtomicWriter(Path root, Mover mover) {
        this(root, mover, COPY_WITH_ATTRIBUTES, DirectorySync.FORCE);
    }

    AtomicWriter(Path root, Mover mover, Copier copier, DirectorySync directorySync) {
        this.root = root;
        this.mover = mover;
        this.copier = copier;
        this.directorySync = directorySync;
    }

    /**
     * Escribe los cambios y después ejecuta {@code finalStep}; si algo falla (también un {@link Error}),
     * el disco queda como estaba. Si no se pudo restaurar algún destino, lanza una
     * {@link UncheckedIOException} que nombra los respaldos conservados, con la falla original como causa.
     */
    void write(ChangeSet changes, Runnable finalStep) {
        Transaction transaction = new Transaction();
        try {
            changes.forEachChange(change -> change.prepareOn(transaction));
            changes.forEachChange(change -> change.commitOn(transaction));
            transaction.syncDirectories();
            finalStep.run();
            transaction.finish();
        } catch (Throwable e) {
            transaction.rollBack(e);
            throw e;
        }
    }

    private final class Transaction implements Staging {

        private final List<Path> createdDirectories = new ArrayList<>();
        private final List<Path> stagedFiles = new ArrayList<>();
        private final List<Path> backups = new ArrayList<>();
        private final Deque<Undo> undos = new ArrayDeque<>();
        private final Map<Path, Path> stagedByTarget = new HashMap<>();
        private final Set<Path> touchedDirectories = new LinkedHashSet<>();

        @Override
        public void stage(Path file, String content) {
            Path target = root.resolve(file);
            try {
                createParentsOf(target);
                Path staged = sibling(target, "oop-tmp");
                stagedFiles.add(staged);
                writeDurably(staged, content);
                stagedByTarget.put(target, staged);
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo preparar " + file + ": " + e.getMessage(), e);
            }
        }

        @Override
        public void replace(Path file) {
            Path target = root.resolve(file);
            touchedDirectories.add(target.getParent());
            try {
                if (Files.exists(target)) {
                    Path backup = backUp(target);
                    undos.push(new Undo(backup, () -> mover.move(backup, target)));
                } else {
                    undos.push(new Undo(null, () -> Files.deleteIfExists(target)));
                }
                mover.move(stagedByTarget.get(target), target);
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo escribir " + file + ": " + e.getMessage(), e);
            }
        }

        @Override
        public void remove(Path file) {
            Path target = root.resolve(file);
            if (!Files.exists(target)) {
                return;
            }
            touchedDirectories.add(target.getParent());
            try {
                Path backup = sibling(target, "oop-bak");
                backups.add(backup);
                mover.move(target, backup);
                undos.push(new Undo(backup, () -> mover.move(backup, target)));
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo borrar " + file + ": " + e.getMessage(), e);
            }
        }

        /** Lleva a disco las entradas de los directorios tocados y las de los directorios creados. */
        void syncDirectories() {
            Set<Path> directories = new LinkedHashSet<>(touchedDirectories);
            createdDirectories.forEach(created -> directories.add(created.getParent()));
            for (Path directory : directories) {
                if (!Files.isDirectory(directory)) {
                    continue; // al deshacer, un directorio creado ya se borró
                }
                try {
                    directorySync.sync(directory);
                } catch (IOException e) {
                    throw new UncheckedIOException("No se pudo llevar a disco el directorio " + root.relativize(directory)
                            + ": " + e.getMessage(), e);
                }
            }
        }

        void finish() {
            backups.forEach(this::deleteQuietly);
            stagedFiles.forEach(this::deleteQuietly);
        }

        void rollBack(Throwable cause) {
            List<Path> kept = new ArrayList<>();
            while (!undos.isEmpty()) {
                undos.pop().runKeepingBackupOnFailure(cause, kept);
            }
            stagedFiles.forEach(this::deleteQuietly);
            backups.stream().filter(backup -> !kept.contains(backup)).forEach(this::deleteQuietly);
            for (int i = createdDirectories.size() - 1; i >= 0; i--) {
                deleteQuietly(createdDirectories.get(i));
            }
            syncRestoredQuietly(cause);
            if (!kept.isEmpty()) {
                throw new UncheckedIOException("La escritura falló y no se pudieron restaurar todos los archivos;"
                        + " respaldos conservados: " + kept, new IOException(cause.getMessage(), cause));
            }
        }

        /** Tras deshacer, intenta llevar a disco las restauraciones; si falla, la falla original manda. */
        private void syncRestoredQuietly(Throwable cause) {
            try {
                syncDirectories();
            } catch (RuntimeException e) {
                cause.addSuppressed(e);
            }
        }

        private Path backUp(Path target) throws IOException {
            Path backup = sibling(target, "oop-bak");
            backups.add(backup);
            copier.copy(target, backup);
            return backup;
        }

        private void createParentsOf(Path target) throws IOException {
            List<Path> missing = new ArrayList<>();
            for (Path directory = target.getParent(); directory != null && !Files.exists(directory);
                    directory = directory.getParent()) {
                missing.addFirst(directory);
            }
            for (Path directory : missing) {
                Files.createDirectory(directory);
                createdDirectories.add(directory);
            }
        }

        private void deleteQuietly(Path path) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                // Un temporal o un directorio que no se pudo borrar no compromete el contenido.
            }
        }
    }

    @FunctionalInterface
    private interface Restoration {
        void run() throws IOException;
    }

    /** Cómo deshacer un paso; {@code backup} es el respaldo que usa, o nulo si no usa ninguno. */
    private record Undo(Path backup, Restoration restoration) {

        void runKeepingBackupOnFailure(Throwable cause, List<Path> kept) {
            try {
                restoration.run();
            } catch (IOException e) {
                cause.addSuppressed(e);
                if (backup != null) {
                    kept.add(backup);
                }
            }
        }
    }

    private static Path sibling(Path target, String suffix) {
        return target.resolveSibling("." + target.getFileName() + "." + UUID.randomUUID() + "." + suffix);
    }

    private static void writeDurably(Path file, String content) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            ByteBuffer bytes = ByteBuffer.wrap(content.getBytes(StandardCharsets.UTF_8));
            while (bytes.hasRemaining()) {
                channel.write(bytes);
            }
            channel.force(true);
        }
    }
}
