package com.github.fpetrola.ooprot.durability;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DirectorySyncTest {

    @TempDir
    Path raiz;

    @Test
    void fuerzaUnDirectorioExistente() throws IOException {
        Files.createDirectories(raiz.resolve("a"));

        assertThatCode(() -> DirectorySync.FORCE.sync(raiz.resolve("a"))).doesNotThrowAnyException();
    }

    @Test
    void unDirectorioQueNoExisteEsUnError() {
        assertThatThrownBy(() -> DirectorySync.FORCE.sync(raiz.resolve("no-existe"))).isInstanceOf(IOException.class);
    }
}
