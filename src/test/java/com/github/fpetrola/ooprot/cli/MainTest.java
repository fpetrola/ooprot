package com.github.fpetrola.ooprot.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
    private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

    private final Main main = new Main(new ByteArrayInputStream(new byte[0]), stdout,
            new PrintStream(stderr, true, StandardCharsets.UTF_8));

    @Test
    void sinArgumentosImprimeElUsoEnStderrYFalla() {
        int codigo = main.run();

        assertThat(codigo).isNotZero();
        assertThat(errores()).contains("serve --workspace <ruta>");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void unComandoDesconocidoImprimeElUsoYFalla() {
        int codigo = main.run("check");

        assertThat(codigo).isNotZero();
        assertThat(errores()).contains("serve --workspace <ruta>");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void serveSinWorkspaceImprimeElUsoYFalla() {
        int codigo = main.run("serve");

        assertThat(codigo).isNotZero();
        assertThat(errores()).contains("serve --workspace <ruta>");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void serveConArgumentosSobrantesFalla() {
        int codigo = main.run("serve", "--workspace", "/tmp", "--otra");

        assertThat(codigo).isNotZero();
        assertThat(stdout.size()).isZero();
    }

    @Test
    void serveConUnWorkspaceQueNoEsDirectorioFalla(@TempDir Path temporal) {
        int codigo = main.run("serve", "--workspace", temporal.resolve("no-existe").toString());

        assertThat(codigo).isEqualTo(2);
        assertThat(errores()).contains("no-existe").contains("Uso: java -jar oopprotocol.jar <comando>");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void todoErrorDeUsoSaleConElMismoCodigoYElMismoTextoDeUso() {
        int sinArgumentos = main.run();
        int serveSinWorkspace = main.run("serve");

        assertThat(sinArgumentos).isEqualTo(2).isEqualTo(serveSinWorkspace);
        assertThat(errores().split("Uso: java -jar oopprotocol.jar <comando>", -1)).hasSize(3);
    }

    @Test
    void serveAtiendeHastaQueSeCierraLaEntradaYTerminaBien(@TempDir Path workspace) {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            int codigo = main.run("serve", "--workspace", workspace.toString());

            assertThat(codigo).isZero();
            assertThat(stdout.size()).isZero();
        });
    }

    private String errores() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
