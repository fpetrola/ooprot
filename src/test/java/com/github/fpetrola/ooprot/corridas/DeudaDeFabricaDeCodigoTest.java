package com.github.fpetrola.ooprot.corridas;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.behavior.RedefineMessage;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Tramo 12d.4 (D-159, D-161): con {@code CODE_FACTORY} en {@code error}, el {@code switch} de {@code Octet.decode} de la
 * corrida real es deuda. La sesión no cierra con ella; redefinir {@code decode} agregando un caso es
 * {@code PREEXISTING_DEBT} (E-178); meter otra fábrica en otro método es una violación nueva. Pero la deuda de
 * {@code CODE_FACTORY} no congela la clase (D-161): la salida necesita agregarle a {@code Octet} el mensaje que reconoce
 * un patrón ({@code fitsMask}) y redefinir el envío que usa la fábrica, así que una escritura que no la agranda se
 * acepta, con la deuda como advertencia.
 */
class DeudaDeFabricaDeCodigoTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void z80() {
        Path recurso = recurso("/corridas/z80-corrida");
        copiar(recurso.resolve("dominio"), raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("z80"));
        copiar(recurso.resolve("tests"), raiz.resolve("src/test/java/com/empresa/proyecto/domain/z80"));
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    /** {@code validateSession} mira lo tocado: después de tocar {@code Octet}, la fábrica no deja cerrar. */
    @Test
    void laSesionNoCierraConLaFabricaDeOctetDecode() {
        agregarElMensajeQueReconoceUnPatronSeAceptaConLaDeudaComoAdvertencia();

        Respuesta respuesta = Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                .execute(workspace, new OperationRequest(Map.of())));

        assertThat(respuesta.campos().get("status")).isNotEqualTo("ok");
        assertThat(respuesta.campos().toString()).contains("CODE_FACTORY").contains("decode/0");
    }

    @Test
    void agregarUnCasoAlSwitchDeDecodeEsPreexistingDebt() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new RedefineMessage(), Map.of("class", "Octet", "method", "decode",
                "intent", "change", "reason", "INC A", "body", "return switch (value) {\n    case 0x00 -> new Nop();\n"
                        + "    case 0x76 -> new Halt();\n    case 0x3C -> new AddAB();\n"
                        + "    default -> throw new IllegalStateException(\"Unsupported opcode: \" + value);\n};"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "PREEXISTING_DEBT");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void agregarElMensajeQueReconoceUnPatronSeAceptaConLaDeudaComoAdvertencia() {
        Respuesta respuesta = escritor.ejecutar(new DefineMessage(), Map.of("class", "Octet", "selector", "fitsMask",
                "params", List.of(Map.of("name", "mask", "type", "int"), Map.of("name", "expected", "type", "int")),
                "returnType", "boolean", "visibility", "public", "body", "return (value & mask) == expected;"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("signals")).anySatisfy(senal -> assertThat(senal.toString())
                .contains("CODE_FACTORY").contains("decode/0"));
    }

    @Test
    void otraFabricaEnOtroMetodoEsUnaViolacionNueva() {
        Respuesta respuesta = escritor.ejecutar(new DefineMessage(), Map.of("class", "Octet", "selector",
                "decodeAlternate", "params", List.of(), "returnType", "Instruction", "visibility", "public",
                "body", "if ((value & 0xC0) == 0x40) {\n    return new Nop();\n}\nif ((value & 0xC7) == 0x06) {\n"
                        + "    return new LoadBImmediate();\n}\nreturn new Halt();"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "TYPE_DISPATCH");
        assertThat(respuesta.campos().toString()).contains("decodeAlternate/0");
    }

    private static Path recurso(String nombre) {
        try {
            return Path.of(DeudaDeFabricaDeCodigoTest.class.getResource(nombre).toURI());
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
