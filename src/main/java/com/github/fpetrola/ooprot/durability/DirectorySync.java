package com.github.fpetrola.ooprot.durability;

import java.io.IOException;
import java.nio.file.Path;

/**
 * {@code fsync} de un directorio, para que sus entradas (renombres, archivos nuevos) sobrevivan a un
 * corte de energía (D-040). Lo usan la escritura atómica y la bitácora; los tests lo sustituyen para
 * observar qué se sincroniza.
 */
@FunctionalInterface
public interface DirectorySync {

    /** Abre el directorio como canal de lectura y lo fuerza a disco; donde no se puede (Windows), sigue. */
    DirectorySync FORCE = new ForcedDirectorySync();

    void sync(Path directory) throws IOException;
}
