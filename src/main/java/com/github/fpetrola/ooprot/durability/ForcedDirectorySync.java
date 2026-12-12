package com.github.fpetrola.ooprot.durability;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.AccessDeniedException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * En Linux y macOS un directorio se abre para lectura y se fuerza a disco. Donde el sistema no permite
 * abrir un directorio como canal (Windows, {@link AccessDeniedException}), un renombre ya es durable
 * y no hay nada que forzar (D-040).
 */
final class ForcedDirectorySync implements DirectorySync {

    @Override
    public void sync(Path directory) throws IOException {
        try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (AccessDeniedException e) {
            // Windows: nada que forzar.
        }
    }
}
