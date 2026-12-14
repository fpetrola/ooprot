package com.github.fpetrola.ooprot.rules.session;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.cli.Main;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.behavior.RedefineMessage;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * La guarda de canal (D-167, tramo 12b, E-175): la huella del dominio que deja cada escritura aplicada se compara con
 * el árbol al abrir cada operación y en {@code validateSession}. Borrar, agregar o editar un {@code .java} por fuera es
 * {@code OUT_OF_CHANNEL}: señal en las operaciones, rechazo en el cierre (P-33 (a)), hasta que el humano reconcilia con
 * {@code oopprotocol accept-tree}.
 */
class ChannelFingerprintTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;
    private final ValidateSession validar = new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()));

    @BeforeEach
    void roles() {
        new Dominios(raiz).con("roles");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
        assertThat(validar().campos()).containsEntry("status", "ok");
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta validar() {
        return Respuesta.de(validar.execute(workspace, new OperationRequest(Map.of())));
    }

    private Respuesta redefinirAdmite() {
        return escritor.ejecutar(new RedefineMessage(), Map.of("class", "Tarjeta", "method", "admite", "body",
                "return limite.cubre(importe.sumar(Dinero.CERO));", "intent", "refactor"));
    }

    private Path archivo(String clase) {
        return raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve(clase + ".java");
    }

    private static String ruta(String clase) {
        return "src/main/java/com/empresa/proyecto/domain/" + clase + ".java";
    }

    private int aceptarArbol() {
        ByteArrayOutputStream errores = new ByteArrayOutputStream();
        return new Main(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream(),
                new PrintStream(errores, true, StandardCharsets.UTF_8)).run("accept-tree", "--workspace", raiz.toString());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> evidencia(Map<String, Object> violacion) {
        return ((List<Map<String, Object>>) violacion.get("evidence")).getFirst();
    }

    private static Map<String, Object> senal(Respuesta respuesta, String regla) {
        return respuesta.lista("signals").stream().filter(senal -> regla.equals(senal.get("rule"))).findFirst()
                .orElseThrow(() -> new AssertionError("sin señal " + regla + ": " + respuesta.campos()));
    }

    @Test
    void lasEscriturasDelProtocoloNoSonCambiosFueraDelCanal() {
        Respuesta escritura = redefinirAdmite();

        assertThat(escritura.campos()).containsEntry("status", "applied");
        assertThat(escritura.campos().toString()).doesNotContain("OUT_OF_CHANNEL");
        assertThat(validar().campos()).containsEntry("status", "ok");
    }

    @Test
    void borrarUnArchivoPorFueraEsSenalAlAbrirLaSiguienteOperacionYNoDejaCerrar() throws IOException {
        Files.delete(archivo("Carrito"));

        Respuesta escritura = redefinirAdmite();
        assertThat(escritura.campos()).containsEntry("status", "applied");
        Map<String, Object> senal = senal(escritura, "OUT_OF_CHANNEL");
        assertThat(senal).containsEntry("severity", "warning").containsEntry("subcode", "FILE_MISSING");
        assertThat(evidencia(senal)).containsEntry("missing", List.of(ruta("Carrito")));

        Respuesta cierre = validar();
        assertThat(cierre.campos()).containsEntry("status", "rejected").containsEntry("rule", "OUT_OF_CHANNEL");
        assertThat(cierre.campos().toString()).contains(ruta("Carrito"));
    }

    @Test
    void laEscrituraSiguienteNoBlanqueaElCambioDeOtroArchivo() throws IOException {
        Files.delete(archivo("Carrito"));
        redefinirAdmite();
        redefinirAdmite();

        assertThat(validar().campos()).containsEntry("rule", "OUT_OF_CHANNEL");
    }

    @Test
    void agregarUnArchivoPorFueraEsFileAdded() throws IOException {
        Files.writeString(archivo("Caja"), """
                package com.empresa.proyecto.domain;

                public final class Caja {
                }
                """);

        Respuesta cierre = validar();

        assertThat(cierre.campos()).containsEntry("status", "rejected").containsEntry("rule", "OUT_OF_CHANNEL");
        assertThat(evidencia(cierre.lista("violations").getFirst())).containsEntry("extra", List.of(ruta("Caja")));
    }

    @Test
    void editarUnArchivoPorFueraEsFileChanged() throws IOException {
        Files.writeString(archivo("Tarjeta"), Files.readString(archivo("Tarjeta"))
                .replace("return limite.cubre(importe);", "return true;"));

        Respuesta cierre = validar();

        assertThat(cierre.campos()).containsEntry("rule", "OUT_OF_CHANNEL");
        assertThat(cierre.lista("violations").getFirst()).containsEntry("subcode", "FILE_CHANGED");
        assertThat(evidencia(cierre.lista("violations").getFirst())).containsEntry("changed", List.of(ruta("Tarjeta")));
    }

    @Test
    void reformatearOCambiarElFinDeLineaNoEsUnCambio() throws IOException {
        String fuente = Files.readString(archivo("Tarjeta"));
        Files.writeString(archivo("Tarjeta"), fuente.replace("\n", "\r\n").replace("    ", "\t")
                .replace("public boolean admite(Dinero importe) {", "public boolean admite(Dinero importe)\n{"));

        assertThat(validar().campos()).containsEntry("status", "ok");
    }

    @Test
    void acceptTreeReconciliaConElServidorAbierto() throws IOException {
        Files.delete(archivo("Carrito"));
        assertThat(validar().campos()).containsEntry("rule", "OUT_OF_CHANNEL");

        assertThat(aceptarArbol()).isZero();

        assertThat(validar().campos()).containsEntry("status", "ok");
        assertThat(Files.readString(workspace.protocolFile("audit.jsonl"))).contains("\"op\":\"acceptTree\"")
                .contains(ruta("Carrito"));
    }

    @Test
    void deshacerElCambioTambienReconcilia() throws IOException {
        String fuente = Files.readString(archivo("Carrito"));
        Files.delete(archivo("Carrito"));
        assertThat(validar().campos()).containsEntry("rule", "OUT_OF_CHANNEL");

        Files.writeString(archivo("Carrito"), fuente);

        assertThat(validar().campos()).containsEntry("status", "ok");
    }

    @Test
    void sinHuellaPreviaSeAdoptaElArbolSinInventarDiferencias(@TempDir Path otro) {
        new Dominios(otro).con("roles");
        try (Workspace nuevo = Workspace.at(otro)) {
            Respuesta cierre = Respuesta.de(validar.execute(nuevo, new OperationRequest(Map.of())));
            assertThat(cierre.campos()).containsEntry("status", "ok");
            assertThat(nuevo.protocolFile("tree.json")).exists();
        }
    }
}
