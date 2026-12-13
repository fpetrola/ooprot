package com.github.fpetrola.ooprot.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.operation.query.ReadSource;
import com.github.fpetrola.ooprot.operation.query.Smells;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Levanta el servidor en proceso sobre streams entubados y le habla JSON-RPC linea por linea,
 * como lo haria Claude Code por stdio.
 */
class ServidorPorStdioTest {

    private static final Duration LIMITE = Duration.ofSeconds(20);

    private final JsonMapper json = JsonMapper.builder().build();
    private final List<String> lineasRecibidas = new ArrayList<>();
    private final ByteArrayOutputStream stdoutCapturado = new ByteArrayOutputStream();

    private PrintStream stdoutOriginal;
    private PipedOutputStream haciaElServidor;
    private BufferedReader desdeElServidor;
    private Thread servidor;

    @TempDir
    Path workspace;

    @BeforeEach
    void levantarServidor() throws IOException {
        stdoutOriginal = System.out;
        System.setOut(new PrintStream(stdoutCapturado, true, StandardCharsets.UTF_8));

        PipedInputStream entradaDelServidor = new PipedInputStream(64 * 1024);
        haciaElServidor = new PipedOutputStream(entradaDelServidor);
        PipedInputStream salidaDelServidor = new PipedInputStream(64 * 1024);
        PipedOutputStream servidorEscribe = new PipedOutputStream(salidaDelServidor);
        desdeElServidor = new BufferedReader(new InputStreamReader(salidaDelServidor, StandardCharsets.UTF_8));

        OperationCatalog catalogo = new OperationCatalog(List.of(new DescribeModel(), new ReadSource(), new Smells(List.of()),
                new OperacionQueFalla("romperse", new IllegalStateException("falla de prueba")),
                new OperacionQueFalla("desbordarse", new StackOverflowError("pila agotada de prueba"))));
        McpServerBootstrap bootstrap = new McpServerBootstrap(catalogo, Workspace.at(workspace));
        servidor = Thread.ofPlatform().name("servidor-mcp-de-prueba")
                .start(() -> bootstrap.serve(entradaDelServidor, servidorEscribe));
    }

    @AfterEach
    void restaurarStdout() throws IOException {
        System.setOut(stdoutOriginal);
        haciaElServidor.close();
    }

    @Test
    void initializeRespondeConLaIdentidadDelServidor() {
        assertTimeoutPreemptively(LIMITE, () -> {
            JsonNode respuesta = inicializar();

            assertThat(respuesta.path("id").asInt()).isEqualTo(1);
            assertThat(respuesta.path("result").path("serverInfo").path("name").asString()).isEqualTo("oop-protocol");
            assertThat(respuesta.path("result").path("capabilities").has("tools")).isTrue();
        });
    }

    @Test
    void toolsListIncluyeDescribeModelConSuEsquema() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode respuesta = pedir(2, "tools/list", Map.of());

            JsonNode herramienta = herramientaLlamada(respuesta.path("result").path("tools"), "describeModel");
            assertThat(herramienta.path("description").asString()).isNotBlank();
            assertThat(herramienta.path("inputSchema").path("type").asString()).isEqualTo("object");
            assertThat(herramienta.path("inputSchema").path("properties").path("package").path("type").asString())
                    .isEqualTo("string");
        });
    }

    @Test
    void toolsListIncluyeReadSourceYSmellsConLaClaseObligatoria() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode herramientas = pedir(2, "tools/list", Map.of()).path("result").path("tools");

            for (String nombre : List.of("readSource", "smells")) {
                JsonNode herramienta = herramientaLlamada(herramientas, nombre);
                assertThat(herramienta.path("inputSchema").path("required").get(0).asString()).isEqualTo("class");
            }
        });
    }

    @Test
    void readSourceDeUnaClaseQueNoEstaSeRechazaComoErrorDeHerramienta() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode resultado = pedir(3, "tools/call", Map.of("name", "readSource", "arguments", Map.of("class", "Libro")))
                    .path("result");

            assertThat(resultado.path("isError").asBoolean()).isTrue();
            assertThat(resultado.path("structuredContent").path("status").asString()).isEqualTo("rejected");
            assertThat(resultado.path("structuredContent").path("rule").asString()).isEqualTo("INVALID_INPUT");
        });
    }

    @Test
    void toolsCallDescribeModelDevuelveOkSinClases() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode respuesta = pedir(3, "tools/call", Map.of("name", "describeModel", "arguments", Map.of()));

            JsonNode resultado = respuesta.path("result");
            JsonNode esperado = json.readTree("{\"op\":\"describeModel\",\"status\":\"ok\",\"classes\":[],\"session\":{\"open\":false,\"pending\":0}}");
            assertThat(resultado.path("isError").asBoolean()).isFalse();
            assertThat(resultado.path("structuredContent")).isEqualTo(esperado);
            assertThat(json.readTree(resultado.path("content").get(0).path("text").asString())).isEqualTo(esperado);
        });
    }

    @Test
    void nadaDelServidorEscribeEnStdoutFueraDelProtocolo() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            pedir(2, "tools/list", Map.of());
            pedir(3, "tools/call", Map.of("name", "describeModel", "arguments", Map.of()));
            terminarSesion();

            assertThat(stdoutCapturado.toString(StandardCharsets.UTF_8)).isEmpty();
            assertThat(lineasRecibidas).hasSize(3).allSatisfy(linea ->
                    assertThat(json.readTree(linea).path("jsonrpc").asString()).isEqualTo("2.0"));
        });
    }

    @Test
    void alCerrarseLaEntradaElServidorTermina() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            terminarSesion();

            assertThat(servidor.isAlive()).isFalse();
        });
    }

    @Test
    void unaLineaMalformadaNoDejaAlServidorColgado() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            enviarTexto("esto no es json");
            enviarTexto("");

            JsonNode respuesta = pedir(2, "ping", Map.of());

            assertThat(respuesta.path("id").asInt()).isEqualTo(2);
            assertThat(respuesta.has("result")).isTrue();
            terminarSesion();
            assertThat(servidor.isAlive()).isFalse();
        });
    }

    @Test
    void unJsonQueNoEsJsonRpcTambienSeDescarta() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            enviarTexto("[1, 2, 3]");

            JsonNode respuesta = pedir(2, "ping", Map.of());

            assertThat(respuesta.path("id").asInt()).isEqualTo(2);
            terminarSesion();
            assertThat(servidor.isAlive()).isFalse();
        });
    }

    @Test
    void toolsCallSinArgumentosSeTrataComoArgumentosVacios() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode respuesta = pedir(3, "tools/call", Map.of("name", "describeModel"));

            assertThat(respuesta.path("result").path("isError").asBoolean()).isFalse();
            assertThat(respuesta.path("result").path("structuredContent").path("status").asString()).isEqualTo("ok");
        });
    }

    @Test
    void toolsCallDeUnaHerramientaDesconocidaRespondeUnErrorJsonRpcDelSdk() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode respuesta = pedir(3, "tools/call", Map.of("name", "writeFile", "arguments", Map.of()));

            assertThat(respuesta.has("result")).isFalse();
            assertThat(respuesta.path("error").path("code").asInt()).isEqualTo(-32602);
            assertThat(respuesta.path("error").path("message").asString()).contains("Unknown tool");
            assertThat(respuesta.path("error").path("data").asString()).contains("writeFile");
        });
    }

    @Test
    void unaExcepcionDeLaOperacionSeRespondeComoErrorInternoSinEscribirNada() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            ArbolDeArchivos antes = ArbolDeArchivos.de(workspace);

            JsonNode respuesta = pedir(3, "tools/call", Map.of("name", "romperse", "arguments", Map.of()));

            JsonNode resultado = respuesta.path("result");
            assertThat(resultado.path("isError").asBoolean()).isTrue();
            assertThat(resultado.path("structuredContent").path("op").asString()).isEqualTo("romperse");
            assertThat(resultado.path("structuredContent").path("status").asString()).isEqualTo("error");
            assertThat(resultado.path("structuredContent").path("rule").asString()).isEqualTo("INTERNAL_ERROR");
            assertThat(resultado.path("structuredContent").path("reason").asString()).isNotBlank()
                    .doesNotContain("falla de prueba").doesNotContain("bitácora");
            assertThat(resultado.path("structuredContent").path("opId").asString()).isNotBlank();
            assertThat(json.readTree(resultado.path("content").get(0).path("text").asString()))
                    .isEqualTo(resultado.path("structuredContent"));
            assertThat(ArbolDeArchivos.de(workspace)).isEqualTo(antes);
        });
    }

    @Test
    void unDesbordeDePilaDeLaOperacionTambienSeRespondeComoErrorInterno() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();

            JsonNode respuesta = pedir(3, "tools/call", Map.of("name", "desbordarse", "arguments", Map.of()));

            assertThat(respuesta.path("result").path("isError").asBoolean()).isTrue();
            assertThat(respuesta.path("result").path("structuredContent").path("rule").asString()).isEqualTo("INTERNAL_ERROR");
        });
    }

    @Test
    void unArgumentoMayorQueElBufferDelPipeNoTrabaAlServidor() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            String paqueteEnorme = "x".repeat(200 * 1024);

            JsonNode respuesta = pedir(3, "tools/call",
                    Map.of("name", "describeModel", "arguments", Map.of("package", paqueteEnorme)));

            assertThat(respuesta.path("id").asInt()).isEqualTo(3);
            assertThat(respuesta.path("result").has("structuredContent")).isTrue();
        });
    }

    @Test
    void unaLineaQueSuperaElTopeSeDescartaYLaSesionSigue() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            String excedida = "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"ping\",\"params\":{\"relleno\":\""
                    + "x".repeat(JsonRpcInputFilter.MAX_LINE_BYTES) + "\"}}";
            enviarTexto(excedida);

            JsonNode respuesta = pedir(2, "ping", Map.of());

            assertThat(respuesta.path("id").asInt()).isEqualTo(2);
            terminarSesion();
            assertThat(lineasRecibidas).hasSize(2);
        });
    }

    private JsonNode inicializar() throws IOException {
        JsonNode respuesta = pedir(1, "initialize", Map.of(
                "protocolVersion", "2025-06-18",
                "capabilities", Map.of(),
                "clientInfo", Map.of("name", "prueba", "version", "0")));
        enviar(Map.of("jsonrpc", "2.0", "method", "notifications/initialized"));
        return respuesta;
    }

    private JsonNode pedir(int id, String metodo, Map<String, Object> parametros) throws IOException {
        enviar(Map.of("jsonrpc", "2.0", "id", id, "method", metodo, "params", parametros));
        String linea = desdeElServidor.readLine();
        lineasRecibidas.add(linea);
        return json.readTree(linea);
    }

    private void enviar(Map<String, Object> mensaje) throws IOException {
        enviarTexto(json.writeValueAsString(mensaje));
    }

    private void enviarTexto(String linea) throws IOException {
        haciaElServidor.write((linea + "\n").getBytes(StandardCharsets.UTF_8));
        haciaElServidor.flush();
    }

    private void terminarSesion() throws IOException, InterruptedException {
        haciaElServidor.close();
        servidor.join();
    }

    /** Operación de prueba cuya ejecución falla con un {@code Throwable} inesperado. */
    private static final class OperacionQueFalla implements Operation {

        private final OperationId nombre;
        private final Throwable falla;

        OperacionQueFalla(String nombre, Throwable falla) {
            this.nombre = new OperationId(nombre);
            this.falla = falla;
        }

        @Override
        public boolean answersTo(OperationId name) {
            return nombre.equals(name);
        }

        @Override
        public <T> T describeOn(OperationDescriber<T> describer) {
            return describer.describe(nombre, "Falla siempre.", ParameterSpec.none());
        }

        @Override
        public Outcome execute(Workspace workspace, OperationRequest request) {
            if (falla instanceof Error error) {
                throw error;
            }
            throw (RuntimeException) falla;
        }
    }

    private static JsonNode herramientaLlamada(JsonNode herramientas, String nombre) {
        for (JsonNode herramienta : herramientas) {
            if (nombre.equals(herramienta.path("name").asString())) {
                return herramienta;
            }
        }
        throw new AssertionError("tools/list no incluye " + nombre + ": " + herramientas);
    }
}
