package com.github.fpetrola.ooprot.rules.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.json.JsonMapper;

/**
 * Alcanzabilidad (D-165, tramo 12c, E-174): {@code UNREACHABLE/CONCEPT} es una clase que nadie construye ni nombra
 * fuera de su propia declaración (en el dominio, la aplicación o los tests); {@code UNREACHABLE/MESSAGE}, un mensaje
 * público sin emisores en ningún lugar de {@code src/} que no cumple un rol ni redefine un supertipo. Es señal, no
 * bloquea (P-32 (a)): un mensaje puede ser API del borde.
 */
class ReachabilityTest {

    private static final String Z80 = "com.empresa.proyecto.domain.z80.";

    @TempDir
    Path raiz;

    /** El dominio final de la corrida real, en su subpaquete, con el test del proyecto que lo usa. */
    private Workspace z80() throws IOException {
        Path recurso = recurso("/corridas/z80-corrida");
        copiar(recurso.resolve("dominio"), raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("z80"));
        copiar(recurso.resolve("tests"), raiz.resolve("src/test/java/com/empresa/proyecto/domain/z80"));
        return Workspace.at(raiz);
    }

    @Test
    void enElZ80MarcaLosConceptosQueNadieConstruye() throws IOException {
        try (Workspace workspace = z80()) {
            DomainSnapshot foto = workspace.snapshot();

            assertThat(foto.unreachableConcepts(foto.qualifiedNames())).containsExactlyInAnyOrder(Z80 + "SubtractB",
                    Z80 + "DecrementB", Z80 + "ConditionalJump", Z80 + "IfZero", Z80 + "IfNotZero", Z80 + "IfCarry",
                    Z80 + "IfNoCarry");
        }
    }

    @Test
    void enElZ80MarcaLosMensajesSinEmisoresYNoLosDeRolNiLosQueUsanLosTests() throws IOException {
        try (Workspace workspace = z80()) {
            DomainSnapshot foto = workspace.snapshot();

            Map<String, List<String>> mensajes = foto.unreachableMessages(foto.qualifiedNames());

            assertThat(mensajes).isEqualTo(Map.of(Z80 + "Z80", List.of("addBToAWithFlags/0")));
            assertThat(mensajes.values().stream().flatMap(List::stream))
                    .as("los mensajes de rol (executeOn, holdsFor, step) y lo que usan los tests (load, read, reset)")
                    .noneMatch(mensaje -> mensaje.startsWith("executeOn/") || mensaje.startsWith("holdsFor/")
                            || mensaje.startsWith("step/") || mensaje.startsWith("load/") || mensaje.startsWith("read/")
                            || mensaje.startsWith("reset/"));
            assertThat(mensajes).as("los mensajes de un concepto inalcanzable no se repiten")
                    .doesNotContainKeys(Z80 + "SubtractB", Z80 + "IfZero");
        }
    }

    /**
     * Desde el tramo 12d, el Z80 de la corrida no cierra por la fábrica de {@code Octet.decode} (D-159) y, desde el 12e,
     * por sus clones (las cuatro condiciones y {@code LoadAImmediate}/{@code LoadBImmediate}, D-162): no por la
     * alcanzabilidad, que es señal.
     */
    @Test
    void validateSessionNoCierraElZ80SoloPorLaFabricaDeCodigo() throws IOException {
        try (Workspace workspace = z80()) {
            Files.writeString(workspace.protocolFile("audit.jsonl"), "{ilegible\n");
        }
        try (Workspace workspace = Workspace.at(raiz)) {
            Respuesta respuesta = Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                    .execute(workspace, new OperationRequest(Map.of())));

            assertThat(respuesta.lista("violations").stream().filter(violacion -> "error".equals(violacion.get("severity")))
                    .map(violacion -> violacion.get("rule") + "/" + violacion.get("subcode")))
                    .containsOnly("TYPE_DISPATCH/CODE_FACTORY", "PARAMETERIZABLE_CLONES/RECEIVER_HOLES");
        }
    }

    /**
     * Sin la fábrica (un {@code decode} que no elige) y con los clones aprobados por un humano
     * ({@code approvedGroups}, D-163), la sesión cierra y la alcanzabilidad viaja como señal.
     */
    @Test
    void validateSessionLasDaComoSenalYCierra() throws IOException {
        try (Workspace workspace = z80()) {
            Files.writeString(workspace.protocolFile("audit.jsonl"), "{ilegible\n");
        }
        Path octet = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("z80/Octet.java");
        String fuente = Files.readString(octet);
        int desde = fuente.indexOf("return switch(value)");
        Files.writeString(octet, fuente.substring(0, desde) + "return new Nop();"
                + fuente.substring(fuente.indexOf("};", desde) + 2));

        try (Workspace workspace = Workspace.at(raiz)) {
            Files.writeString(workspace.protocolFile("audit.jsonl"), "{ilegible\n");
            Respuesta respuesta = Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.from(JsonMapper.builder().build().readTree(
                    "{\"parameterizableClones\": {\"approvedGroups\": [\"IfZero,IfNotZero,IfCarry,IfNoCarry\","
                            + " \"LoadAImmediate,LoadBImmediate\"]}}"))))
                    .execute(workspace, new OperationRequest(Map.of())));

            assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "ok");
            List<String> senales = respuesta.lista("signals").stream()
                    .filter(senal -> "UNREACHABLE".equals(senal.get("rule")))
                    .map(senal -> senal.get("subcode") + " " + senal.get("evidence")).toList();
            assertThat(senales).anyMatch(senal -> senal.startsWith("CONCEPT") && senal.contains(Z80 + "IfZero"));
            assertThat(senales).anyMatch(senal -> senal.startsWith("MESSAGE") && senal.contains("addBToAWithFlags"));
            assertThat(respuesta.lista("signals").stream().filter(senal -> "UNREACHABLE".equals(senal.get("rule"))))
                    .allMatch(senal -> "warning".equals(senal.get("severity")));
        }
    }

    @Test
    void unDominioConectadoNoTieneSenales() {
        new Dominios(raiz).con("roles");
        try (Workspace workspace = Workspace.at(raiz)) {
            DomainSnapshot foto = workspace.snapshot();

            assertThat(foto.unreachableConcepts(List.of("com.empresa.proyecto.domain.Dinero",
                    "com.empresa.proyecto.domain.ValeDeRegalo"))).isEmpty();
            assertThat(foto.unreachableMessages(List.of("com.empresa.proyecto.domain.Dinero"))).isEmpty();
        }
    }

    private static Path recurso(String nombre) {
        try {
            return Path.of(ReachabilityTest.class.getResource(nombre).toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void copiar(Path origen, Path destino) {
        try (Stream<Path> fuentes = Files.list(origen)) {
            Files.createDirectories(destino);
            for (Path fuente : fuentes.toList()) {
                Files.copy(fuente, destino.resolve(fuente.getFileName().toString()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
