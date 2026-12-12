package com.github.fpetrola.ooprot.workspace;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;

/** Un cambio sobre un archivo del workspace: escribirlo con un contenido o borrarlo. */
sealed interface FileChange {

    /** El archivo, relativo a la raíz del workspace, normalizado. */
    Path file();

    /** Aplica el cambio a un mapa de fuentes en memoria (para armar otra foto). */
    void applyTo(Map<Path, String> sources);

    /** Primera fase de la escritura atómica: dejar listo lo que haga falta sin tocar el destino. */
    void prepareOn(AtomicWriter.Staging staging);

    /** Segunda fase: aplicar el cambio sobre el destino. */
    void commitOn(AtomicWriter.Staging staging);

    default boolean staysWithin(Path directory) {
        return !file().isAbsolute() && file().startsWith(directory.normalize()) && !file().equals(directory.normalize());
    }

    default String describe() {
        return file().toString().replace(File.separatorChar, '/');
    }

    record Write(Path file, String content) implements FileChange {

        @Override
        public void applyTo(Map<Path, String> sources) {
            sources.put(file, content);
        }

        @Override
        public void prepareOn(AtomicWriter.Staging staging) {
            staging.stage(file, content);
        }

        @Override
        public void commitOn(AtomicWriter.Staging staging) {
            staging.replace(file);
        }
    }

    record Delete(Path file) implements FileChange {

        @Override
        public void applyTo(Map<Path, String> sources) {
            sources.remove(file);
        }

        @Override
        public void prepareOn(AtomicWriter.Staging staging) {
            // Borrar no necesita preparación: el respaldo se toma al confirmar.
        }

        @Override
        public void commitOn(AtomicWriter.Staging staging) {
            staging.remove(file);
        }
    }
}
