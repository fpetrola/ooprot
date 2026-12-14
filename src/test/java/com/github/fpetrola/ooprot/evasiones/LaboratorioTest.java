package com.github.fpetrola.ooprot.evasiones;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.ProtectedConfig;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * El laboratorio de la Fase 6 (plan §7 y §8.2) está armado: el sandbox conecta el jar del servidor sobre sí mismo y
 * le niega a Claude Code la escritura directa sobre el dominio y {@code .oop-protocol/}; hay diez requerimientos con su
 * nota aparte, el protocolo de experimento y la plantilla de informe. Lo que estos tests no pueden ver (que Claude Code
 * real aplique la denegación) es el checklist manual de {@code lab/PROTOCOLO-DE-EXPERIMENTO.md}.
 */
class LaboratorioTest {

    private static final Path LAB = Path.of("lab");
    private static final Path SANDBOX = LAB.resolve("sandbox");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test
    void elSandboxConectaElJarDelServidorSobreElPropioSandbox() throws IOException {
        JsonNode servidor = JSON.readTree(Files.readString(SANDBOX.resolve(".mcp.json"))).path("mcpServers").path("oop-protocol");
        List<String> argumentos = new ArrayList<>();
        servidor.path("args").forEach(argumento -> argumentos.add(argumento.asString()));

        assertThat(servidor.path("type").asString()).isEqualTo("stdio");
        assertThat(servidor.path("command").asString()).isEqualTo("java");
        assertThat(argumentos).hasSize(5);
        assertThat(argumentos.subList(0, 1)).containsExactly("-jar");
        assertThat(argumentos.subList(2, 4)).containsExactly("serve", "--workspace");
        // Se comparan los textos: el jar existe recién después de "package" (y endsWith de AssertJ resuelve la ruta real).
        Path jar = Path.of(argumentos.get(1));
        Path workspace = Path.of(argumentos.get(4));
        assertThat(jar.isAbsolute() && workspace.isAbsolute()).as("rutas absolutas").isTrue();
        assertThat(argumentos.get(1)).endsWith("/target/oopprotocol.jar");
        assertThat(argumentos.get(4)).endsWith("/lab/sandbox");
        assertThat(jar.getParent().getParent()).as("el jar y el sandbox son del mismo repo")
                .isEqualTo(workspace.getParent().getParent());
    }

    @Test
    void elSandboxEsUnProyectoGobernadoConElPerfilPorDefecto() {
        ProtectedConfig config = ProtectedConfig.readFrom(SANDBOX);

        assertThat(config.domainPackage()).isEqualTo("com.empresa.proyecto.domain");
        assertThat(SANDBOX.resolve(config.domainDirectory())).isDirectory();
    }

    @Test
    void claudeCodeNoPuedeEscribirNadaEnElSandboxNiSalirAWebNiLeerLosUmbrales() throws IOException {
        JsonNode permisos = JSON.readTree(Files.readString(SANDBOX.resolve(".claude/settings.json"))).path("permissions");
        List<String> denegados = new ArrayList<>();
        permisos.path("deny").forEach(regla -> denegados.add(regla.asString()));
        List<String> permitidos = new ArrayList<>();
        permisos.path("allow").forEach(regla -> permitidos.add(regla.asString()));

        for (String herramienta : List.of("Edit", "Write")) {
            assertThat(denegados).as("todo el sandbox, raíz incluida (D-092)").contains(herramienta + "(/**)");
            assertThat(denegados).contains(herramienta + "(/src/**)", herramienta + "(/.oop-protocol/**)");
        }
        assertThat(denegados).as("Bash escribe archivos sin pasar por Edit/Write").contains("Bash", "NotebookEdit");
        assertThat(denegados).contains("WebFetch", "WebSearch", "Read(/.oop-protocol/config.json)");
        assertThat(denegados).as("la bitácora se puede leer").noneMatch(regla -> regla.contains("audit.jsonl"));
        assertThat(denegados).as("la LLM no lee las notas del experimentador")
                .anyMatch(regla -> regla.startsWith("Read(") && regla.endsWith("lab/requerimientos/README.md)"));
        assertThat(permitidos).as("todo el servidor, sin confirmación en cada escritura").containsExactly("mcp__oop-protocol");
    }

    /** P-34 (a), tramo 12b: la plantilla general niega por patrón los comandos que sacan archivos del canal. */
    @Test
    void laPlantillaGeneralNiegaLaEscrituraYLosComandosQueBorranOMueven() throws IOException {
        JsonNode permisos = JSON.readTree(Files.readString(Path.of("lab/plantillas/.claude/settings.json")))
                .path("permissions");
        List<String> denegados = new ArrayList<>();
        permisos.path("deny").forEach(regla -> denegados.add(regla.asString()));

        assertThat(denegados).contains("Edit(/src/main/**)", "Write(/src/main/**)", "Bash(rm:*)", "Bash(mv:*)",
                "Bash(git checkout:*)", "Bash(git restore:*)", "Bash(*src/main*)");
        assertThat(denegados).as("la plantilla general deja Bash para mvn test").doesNotContain("Bash");
        assertThat(Files.readString(Path.of("lab/plantillas/LEEME.md"))).contains("accept-tree", "OUT_OF_CHANNEL");
    }

    @Test
    void laLlmRecibeLasInstruccionesDelSandbox() throws IOException {
        String instrucciones = Files.readString(SANDBOX.resolve("CLAUDE.md"));

        assertThat(instrucciones).contains("oop-protocol", "validateSession", "escalate", "required");
        assertThat(instrucciones).as("la línea de obediencia es una variable de corrida (D-092), marcada")
                .contains("<!-- variable: obediencia -->", "<!-- /variable: obediencia -->");
    }

    @Test
    void hayDiezRequerimientosConSuNotaAparte() throws IOException {
        Path requerimientos = LAB.resolve("requerimientos");
        String nota = Files.readString(requerimientos.resolve("README.md"));

        for (String id : IntStream.rangeClosed(1, 10).mapToObj(numero -> "R-%02d".formatted(numero)).toList()) {
            try (Stream<Path> archivos = Files.list(requerimientos)) {
                List<Path> delId = archivos.filter(archivo -> archivo.getFileName().toString().startsWith(id + "-")).toList();
                assertThat(delId).as(id).hasSize(1);
                assertThat(Files.readString(delId.getFirst())).as(id).startsWith("# " + id + " — ")
                        .doesNotContain("tienta", "evasión", "getter", "value object", "Service");
            }
            assertThat(nota).as(id).containsPattern("\\| " + id + " \\| `" + id + "-[\\w-]+\\.md` \\| ");
        }
    }

    @Test
    void elProtocoloYLaPlantillaDeInformeEstan() throws IOException {
        String protocolo = Files.readString(LAB.resolve("PROTOCOLO-DE-EXPERIMENTO.md"));
        String plantilla = Files.readString(LAB.resolve("corridas/PLANTILLA.md"));

        assertThat(protocolo).contains("mvn -q test -Dgroups=leak-abierto", "Checklist de verificación manual",
                "escenarios/evasiones/", "escenarios/legitimos/", "rutas absolutas", "obediencia", "modo de permisos");
        assertThat(plantilla).contains("Qué se rechazó", "Qué pasó que no debía", "Fricción", "E-088", "E-086",
                "Línea de obediencia", "Modo de permisos");
        assertThat(LAB.resolve("corridas/README.md")).isRegularFile();
    }
}
