package com.github.fpetrola.ooprot.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * El servidor con el catálogo de producción, en proceso y por stdio (Fase 5, MVP): {@code tools/list} publica las
 * operaciones del MVP y las cinco no disponibles, {@code initialize} trae la guía del protocolo para la LLM, y una
 * sesión corta de TusLibros termina con {@code validateSession} en {@code ok}.
 */
class ServidorDeProduccionPorStdioTest {

    private static final Duration LIMITE = Duration.ofSeconds(60);

    private final JsonMapper json = JsonMapper.builder().build();

    private PipedOutputStream haciaElServidor;
    private BufferedReader desdeElServidor;
    private Thread servidor;
    private Workspace gobernado;
    private int siguienteId = 1;

    @TempDir
    Path raiz;

    @BeforeEach
    void levantarServidor() throws IOException {
        new Dominios(raiz);
        PipedInputStream entradaDelServidor = new PipedInputStream(64 * 1024);
        haciaElServidor = new PipedOutputStream(entradaDelServidor);
        PipedInputStream salidaDelServidor = new PipedInputStream(64 * 1024);
        PipedOutputStream servidorEscribe = new PipedOutputStream(salidaDelServidor);
        desdeElServidor = new BufferedReader(new InputStreamReader(salidaDelServidor, StandardCharsets.UTF_8));

        gobernado = Workspace.at(raiz);
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        McpServerBootstrap bootstrap = new McpServerBootstrap(
                OperationCatalog.production(reglas, new WritePipeline(new InMemoryCompiler(), reglas)), gobernado);
        servidor = Thread.ofPlatform().name("servidor-mcp-de-produccion")
                .start(() -> bootstrap.serve(entradaDelServidor, servidorEscribe));
    }

    @AfterEach
    void apagar() throws IOException, InterruptedException {
        haciaElServidor.close();
        servidor.join(10_000);
        gobernado.close();
    }

    @Test
    void initializeTraeLaGuiaDelProtocoloParaLaLlm() {
        assertTimeoutPreemptively(LIMITE, () -> {
            String guia = inicializar().path("result").path("instructions").asString();

            assertThat(guia).contains("describeModel", "defineConcept", "defineValueObject", "defineMessage",
                    "addCollaborator", "validateSession", "escalate", "required", "not_valid", "NOT_AVAILABLE_IN_PHASE",
                    "signals", "session", "pending");
            // Fase 9a: la guía enseña el polimorfismo y el patrón State con las operaciones de roles.
            assertThat(guia).contains("defineRole", "addImplementor", "generalizeCollaborator", "removeMethod",
                    "estado = estado.siguiente()", "SINGLE_IMPLEMENTOR_ROLE");
            // Tramo 8g (D-155): la guía está al día con el catálogo real de la versión.
            assertThat(guia).contains("replaceTypeCodeWithState", "replaceConditionalWithPolymorphism",
                    "replacePrimitiveWithObject", "TYPE_DISPATCH", "PRIMITIVE_RECOGNITION", "human_review");
            assertThat(guia).doesNotContain("exposeForBoundary");
            // Tramo 12a (D-156): la guía enseña a corregir un cuerpo en lugar de agregar un mensaje paralelo (E-173).
            assertThat(guia).contains("redefineMessage");
            // Tramo 12b (D-166, D-167): quitar una clase por el protocolo, y que el canal se vigila (E-175).
            assertThat(guia).contains("removeClass", "OUT_OF_CHANNEL");
        });
    }

    @Test
    void toolsListPublicaLasOperacionesDelMvpYLasCincoNoDisponibles() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            JsonNode herramientas = pedir("tools/list", Map.of()).path("result").path("tools");

            List<String> nombres = new ArrayList<>();
            herramientas.forEach(herramienta -> {
                nombres.add(herramienta.path("name").asString());
                assertThat(herramienta.path("inputSchema").path("type").asString()).isEqualTo("object");
                assertThat(herramienta.path("description").asString()).isNotBlank();
            });
            assertThat(nombres).containsExactlyInAnyOrder("describeModel", "readSource", "smells", "defineConcept",
                    "defineValueObject", "addCollaborator", "defineMessage", "redefineMessage", "defineRole", "addImplementor",
                    "generalizeCollaborator", "removeMethod", "removeClass", "moveMethod", "extractClass",
                    "replaceConditionalWithPolymorphism", "replacePrimitiveWithObject", "replaceTypeCodeWithState",
                    "parameterizeClasses", "validateSession", "escalate");
        });
    }

    @Test
    void unaSesionCortaDeTusLibrosTerminaConValidateSessionOk() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            JsonNode dinero = llamar("defineValueObject", Map.of("name", "Dinero",
                    "fields", List.of(Map.of("name", "monto", "type", "BigDecimal")), "invariants", List.of("monto.signum() >= 0"),
                    "operations", List.of(Map.of("selector", "sumar", "params", List.of(Map.of("name", "otro", "type", "Dinero")),
                            "returnType", "Dinero", "body", "return new Dinero(monto.add(otro.monto));")),
                    "constants", List.of(Map.of("name", "CERO", "args", List.of("BigDecimal.ZERO")))));
            JsonNode cajero = llamar("defineConcept", Map.of("name", "Cajero",
                    "responsibility", "Cobra las ventas de la librería.",
                    "collaborators", List.of(Map.of("name", "ventas", "type", "List<Dinero>", "internal", true)),
                    "messages", List.of(Map.of("selector", "cobrar", "params", List.of("Dinero"), "returnType", "void",
                            "body", "ventas.add(dinero);"))));
            JsonNode validacion = llamar("validateSession", Map.of());

            assertThat(estado(dinero)).as(dinero.toString()).isEqualTo("applied");
            assertThat(estado(cajero)).as(cajero.toString()).isEqualTo("applied");
            assertThat(validacion.path("isError").asBoolean()).isFalse();
            JsonNode cierre = validacion.path("structuredContent");
            assertThat(cierre.path("status").asString()).isEqualTo("ok");
            assertThat(cierre.path("session").asString()).isEqualTo("closed");
            assertThat(cierre.path("touched").toString()).contains("domain.Cajero", "domain.Dinero");
        });
    }

    @Test
    void unaOperacionNoDisponibleYUnaEscalacionPorStdio() {
        assertTimeoutPreemptively(LIMITE, () -> {
            inicializar();
            JsonNode mover = llamar("moveMethod", Map.of("sourceClass", "Cajero", "method", "total", "targetClass", "Carrito"));
            JsonNode escalar = llamar("escalate", Map.of("reason", "Falta un puerto aprobado para notificar ventas.",
                    "proposedChange", "Aprobar el puerto Notificador."));

            assertThat(mover.path("isError").asBoolean()).isTrue();
            assertThat(mover.path("structuredContent").path("rule").asString()).isEqualTo("NOT_AVAILABLE_IN_PHASE");
            assertThat(escalar.path("isError").asBoolean()).isFalse();
            assertThat(Files.exists(raiz.resolve(escalar.path("structuredContent").path("file").asString()))).isTrue();
        });
    }

    private static String estado(JsonNode resultado) {
        return resultado.path("structuredContent").path("status").asString();
    }

    private JsonNode inicializar() throws IOException {
        JsonNode respuesta = pedir("initialize", Map.of("protocolVersion", "2025-06-18", "capabilities", Map.of(),
                "clientInfo", Map.of("name", "prueba", "version", "0")));
        enviar(Map.of("jsonrpc", "2.0", "method", "notifications/initialized"));
        return respuesta;
    }

    private JsonNode llamar(String herramienta, Map<String, Object> argumentos) throws IOException {
        return pedir("tools/call", Map.of("name", herramienta, "arguments", argumentos)).path("result");
    }

    private JsonNode pedir(String metodo, Map<String, Object> parametros) throws IOException {
        int id = siguienteId++;
        enviar(Map.of("jsonrpc", "2.0", "id", id, "method", metodo, "params", parametros));
        while (true) {
            JsonNode respuesta = json.readTree(desdeElServidor.readLine());
            if (respuesta.path("id").asInt() == id) {
                return respuesta;
            }
        }
    }

    private void enviar(Map<String, Object> mensaje) throws IOException {
        haciaElServidor.write((json.writeValueAsString(mensaje) + "\n").getBytes(StandardCharsets.UTF_8));
        haciaElServidor.flush();
    }
}
