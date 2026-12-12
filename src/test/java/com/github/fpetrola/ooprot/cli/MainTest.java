package com.github.fpetrola.ooprot.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    @Test
    void serveFallaAlArrancarSiNoHayUnJdk(@TempDir Path workspace) {
        Main sinCompilador = new Main(new ByteArrayInputStream(new byte[0]), stdout,
                new PrintStream(stderr, true, StandardCharsets.UTF_8), () -> null);

        int codigo = sinCompilador.run("serve", "--workspace", workspace.toString());

        assertThat(codigo).isNotZero().isNotEqualTo(2);
        assertThat(errores()).contains("JDK");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void unErrorAlLeerLaEntradaNoTerminaConCodigoCero(@TempDir Path workspace) {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            InputStream rota = new InputStream() {
                @Override
                public int read() throws IOException {
                    throw new IOException("stdin roto");
                }
            };
            Main conEntradaRota = new Main(rota, stdout, new PrintStream(stderr, true, StandardCharsets.UTF_8));

            int codigo = conEntradaRota.run("serve", "--workspace", workspace.toString());

            assertThat(codigo).isNotZero().isNotEqualTo(2);
            assertThat(errores()).contains("stdin roto");
        });
    }

    @Test
    void serveFallaAlArrancarSiLaConfiguracionEsInvalida(@TempDir Path workspace) throws IOException {
        Files.createDirectories(workspace.resolve(".oop-protocol"));
        Files.writeString(workspace.resolve(".oop-protocol/config.json"), "{\"domainPackage\": \"no..valido\"}");

        int codigo = main.run("serve", "--workspace", workspace.toString());

        assertThat(codigo).isNotZero().isNotEqualTo(2);
        assertThat(errores()).contains("domainPackage");
        assertThat(stdout.size()).isZero();
    }

    @Test
    void serveFallaAlArrancarSiElDominioSeAlcanzaPorUnEnlaceSimbolico(@TempDir Path workspace, @TempDir Path afuera)
            throws IOException {
        Files.createDirectories(workspace.resolve("src/main/java/com/empresa"));
        Files.createSymbolicLink(workspace.resolve("src/main/java/com/empresa/proyecto"), afuera);

        int codigo = main.run("serve", "--workspace", workspace.toString());

        assertThat(codigo).isEqualTo(1);
        assertThat(errores()).contains("enlace");
        assertThat(stdout.size()).isZero();
    }

    private String errores() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
