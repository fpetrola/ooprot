package com.github.fpetrola.ooprot.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.fpetrola.ooprot.workspace.WorkspaceInUseException;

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

    /** D-025, Fase 4: serve publica las escrituras de modelado y comportamiento del catálogo de producción. */
    @Test
    void servePublicaLasOperacionesDeEscrituraDelCatalogoDeProduccion(@TempDir Path workspace) throws IOException {
        java.io.PipedInputStream entrada = new java.io.PipedInputStream(64 * 1024);
        java.io.PipedOutputStream haciaElServidor = new java.io.PipedOutputStream(entrada);
        java.io.PipedInputStream salida = new java.io.PipedInputStream(256 * 1024);
        java.io.PipedOutputStream servidorEscribe = new java.io.PipedOutputStream(salida);
        BufferedReader respuestas = new BufferedReader(new InputStreamReader(salida, StandardCharsets.UTF_8));
        Main conTuberias = new Main(entrada, servidorEscribe, new PrintStream(stderr, true, StandardCharsets.UTF_8));
        Thread servidor = Thread.ofPlatform().start(() -> conTuberias.run("serve", "--workspace", workspace.toString()));

        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            haciaElServidor.write(("""
                    {"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"prueba","version":"1"}}}
                    """).getBytes(StandardCharsets.UTF_8));
            haciaElServidor.flush();
            respuestas.readLine();
            haciaElServidor.write(("""
                    {"jsonrpc":"2.0","method":"notifications/initialized"}
                    {"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}
                    """).getBytes(StandardCharsets.UTF_8));
            haciaElServidor.flush();

            assertThat(respuestas.readLine()).contains("\"defineConcept\"", "\"defineValueObject\"",
                    "\"addCollaborator\"", "\"defineMessage\"");
            haciaElServidor.close();
            servidor.join();
        });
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

    @Test
    void serveFallaAlArrancarSiOtroServeAtiendeElMismoWorkspace(@TempDir Path workspace) {
        try (Workspace enUso = Workspace.at(workspace)) {
            int codigo = main.run("serve", "--workspace", workspace.toString());

            assertThat(codigo).isEqualTo(1);
            assertThat(errores()).contains("otro proceso");
            assertThat(stdout.size()).isZero();
        }
    }

    @Test
    void alTerminarServeLiberaElWorkspace(@TempDir Path workspace) {
        assertThat(main.run("serve", "--workspace", workspace.toString())).isZero();

        try (Workspace otra = Workspace.at(workspace)) {
            assertThat(otra.protocolFile("serve.lock")).exists();
        }
    }

    /** El candado es del sistema operativo: un {@code serve} en otro proceso también bloquea el workspace. */
    @Test
    void unServeEnOtroProcesoBloqueaElWorkspace(@TempDir Path workspace) throws Exception {
        Process otro = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"), Main.class.getName(), "serve", "--workspace", workspace.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            BufferedReader erroresDelOtro = new BufferedReader(new InputStreamReader(otro.getErrorStream(), StandardCharsets.UTF_8));
            assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
                String linea;
                do {
                    linea = erroresDelOtro.readLine();
                } while (linea != null && !linea.contains("atendiendo"));
                assertThat(linea).isNotNull();
            });

            assertThatThrownBy(() -> Workspace.at(workspace)).isInstanceOf(WorkspaceInUseException.class);
        } finally {
            otro.getOutputStream().close();
            assertThat(otro.waitFor(30, TimeUnit.SECONDS)).isTrue();
        }
        try (Workspace liberado = Workspace.at(workspace)) {
            assertThat(liberado.protocolFile("serve.lock")).exists();
        }
    }

    private String errores() {
        return stderr.toString(StandardCharsets.UTF_8);
    }

    /** Tramo 12b (D-167): la reconciliación del humano es un comando de la CLI, fuera del MCP. */
    @Test
    void acceptTreeSinWorkspaceImprimeElUsoYFalla() {
        int codigo = main.run("accept-tree");

        assertThat(codigo).isNotZero();
        assertThat(errores()).contains("accept-tree --workspace <ruta>", "serve --workspace <ruta>");
    }
}
