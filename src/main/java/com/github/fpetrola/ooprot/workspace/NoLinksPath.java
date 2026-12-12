package com.github.fpetrola.ooprot.workspace;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

/**
 * Una ruta relativa a la raíz del workspace que no debe pasar por enlaces simbólicos: la parte que
 * existe en disco tiene que resolver, con {@code toRealPath()}, exactamente a la misma ruta bajo la
 * raíz real. Así una escritura o una lectura no puede salir del dominio por un enlace (D-032).
 */
final class NoLinksPath {

    private final Path root;
    private final Path relative;

    NoLinksPath(Path root, Path relative) {
        this.root = root;
        this.relative = relative.normalize();
    }

    boolean holds() {
        if (relative.isAbsolute() || relative.startsWith("..")) {
            return false;
        }
        try {
            Path realRoot = root.toRealPath();
            Path existing = deepestExisting(root.resolve(relative));
            if (Files.isSymbolicLink(existing)) {
                return false;
            }
            return existing.toRealPath().equals(realRoot.resolve(root.relativize(existing)).normalize());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo verificar la ruta " + relative, e);
        }
    }

    private static Path deepestExisting(Path path) {
        Path candidate = path;
        while (candidate != null && !Files.exists(candidate, LinkOption.NOFOLLOW_LINKS)) {
            candidate = candidate.getParent();
        }
        if (candidate == null) {
            throw new IllegalStateException("Ningún ancestro de " + path + " existe");
        }
        return candidate;
    }
}
