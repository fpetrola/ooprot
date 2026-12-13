package com.github.fpetrola.ooprot.operation.control;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code escalate} (Fase 5): pide revisión humana cuando el protocolo no alcanza. Deja la propuesta en
 * {@code .oop-protocol/escalations/<utc>-<opId>.json} con {@code status: "pending"}, la registra en la bitácora y
 * no toca código.
 */
class EscalateTest {

    private static final Instant AHORA = Instant.parse("2026-12-11T20:34:43Z");
    private static final String MOTIVO = "Hace falta notificar cada venta a contabilidad y el puerto Notificador no está aprobado.";
    private static final String PROPUESTA = "Agregar Notificador a roles.approvedPorts y definir el rol con avisarVenta(Dinero importe).";

    @TempDir
    Path raiz;

    private Workspace workspace;
    private final Escalate escalar = new Escalate(Clock.fixed(AHORA, ZoneOffset.UTC));
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void abrir() {
        new Dominios(raiz).con("tuslibros");
        workspace = Workspace.at(raiz);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta escalar(Map<String, Object> argumentos) {
        return Respuesta.de(escalar.execute(workspace, new OperationRequest(argumentos)));
    }

    @Test
    void dejaLaPropuestaPendienteYRespondeAppliedConArchivoYOpId() throws IOException {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz.resolve("src"));

        Respuesta respuesta = escalar(Map.of("reason", MOTIVO, "proposedChange", PROPUESTA));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.campos()).containsEntry("op", "escalate").containsEntry("status", "applied")
                .containsOnlyKeys("op", "status", "file", "opId");
        String opId = (String) respuesta.campos().get("opId");
        assertThat(respuesta.campos()).containsEntry("file", ".oop-protocol/escalations/20261211T203443Z-" + opId + ".json");
        JsonNode escalacion = json.readTree(raiz.resolve((String) respuesta.campos().get("file")).toFile());
        assertThat(escalacion.path("status").asString()).isEqualTo("pending");
        assertThat(escalacion.path("opId").asString()).isEqualTo(opId);
        assertThat(escalacion.path("at").asString()).isEqualTo("2026-12-11T20:34:43Z");
        assertThat(escalacion.path("reason").asString()).isEqualTo(MOTIVO);
        assertThat(escalacion.path("proposedChange").asString()).isEqualTo(PROPUESTA);
        assertThat(ArbolDeArchivos.de(raiz.resolve("src"))).isEqualTo(antes);
    }

    @Test
    void laBitacoraRegistraLaEscalacionConElMismoOpIdYNoTocaLaSesion() throws IOException {
        Respuesta respuesta = escalar(Map.of("reason", MOTIVO, "proposedChange", PROPUESTA));

        JsonNode linea = json.readTree(Files.readAllLines(raiz.resolve(".oop-protocol/audit.jsonl")).getLast());
        assertThat(linea.path("op").asString()).isEqualTo("escalate");
        assertThat(linea.path("status").asString()).isEqualTo("applied");
        assertThat(linea.path("opId").asString()).isEqualTo(respuesta.campos().get("opId"));
        assertThat(linea.path("file").asString()).isEqualTo(respuesta.campos().get("file"));
        assertThat(linea.path("args").path("reason").asString()).isEqualTo(MOTIVO);
        assertThat(workspace.journal().session().touched()).isEmpty();
    }

    @Test
    void cadaEscalacionTieneSuArchivo() throws IOException {
        escalar(Map.of("reason", MOTIVO, "proposedChange", PROPUESTA));
        escalar(Map.of("reason", MOTIVO, "proposedChange", "Otra propuesta."));

        try (Stream<Path> archivos = Files.list(raiz.resolve(".oop-protocol/escalations"))) {
            assertThat(archivos.toList()).hasSize(2);
        }
    }

    /** Un texto con saltos de línea o tabulaciones es válido: una propuesta puede tener varios renglones. */
    @Test
    void unTextoDeVariosRenglonesEsValido() {
        Respuesta respuesta = escalar(Map.of("reason", "Primero.\nSegundo.\tTercero.", "proposedChange", PROPUESTA));

        assertThat(respuesta.campos()).containsEntry("status", "applied");
    }

    /** {@code \r\n} (un cliente de Windows) es un salto de línea: se normaliza a {@code \n}; un {@code \r} suelto no. */
    @Test
    void unRetornoDeCarroSeguidoDeSaltoSeNormalizaASalto() throws IOException {
        Respuesta respuesta = escalar(Map.of("reason", "Primero.\r\nSegundo.", "proposedChange", "a\r\nb"));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        JsonNode escalacion = json.readTree(raiz.resolve((String) respuesta.campos().get("file")).toFile());
        assertThat(escalacion.path("reason").asString()).isEqualTo("Primero.\nSegundo.");
        assertThat(escalacion.path("proposedChange").asString()).isEqualTo("a\nb");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "con campana \u0007", "con escape \u001b[2J", "con nulo \u0000", "con retorno \r",
            "con bidi \u202e al revés", "con aislador \u2066", "con ancho cero \u200b", "con BOM \ufeff",
            "con separador de línea \u2028", "con separador de párrafo \u2029", "con suave \u00ad"})
    void unMotivoVacioOConCaracteresDeControlODeFormatoEsEntradaInvalida(String motivo) {
        Respuesta respuesta = escalar(Map.of("reason", motivo, "proposedChange", PROPUESTA));

        assertThat(respuesta.campos()).as(motivo).containsEntry("status", "rejected").containsEntry("rule", "INVALID_INPUT");
        assertThat(raiz.resolve(".oop-protocol/escalations")).doesNotExist();
    }

    @Test
    void unTextoMasLargoQueElTopeEsEntradaInvalida() {
        Respuesta motivoLargo = escalar(Map.of("reason", "x".repeat(Escalate.MAX_LENGTH + 1), "proposedChange", PROPUESTA));
        Respuesta propuestaLarga = escalar(Map.of("reason", MOTIVO, "proposedChange", "y".repeat(Escalate.MAX_LENGTH + 1)));
        Respuesta enElTope = escalar(Map.of("reason", "x".repeat(Escalate.MAX_LENGTH), "proposedChange", PROPUESTA));

        assertThat(motivoLargo.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(propuestaLarga.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(String.valueOf(propuestaLarga.lista("evidence"))).contains("proposedChange");
        assertThat(enElTope.campos()).containsEntry("status", "applied");
    }

    @Test
    void faltaUnArgumentoOSobraOtroEsEntradaInvalida() {
        Map<String, Object> deMas = new HashMap<>(Map.of("reason", MOTIVO, "proposedChange", PROPUESTA));
        deMas.put("urgencia", "alta");

        Respuesta sinPropuesta = escalar(Map.of("reason", MOTIVO));
        Respuesta conDeMas = escalar(deMas);

        assertThat(sinPropuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(conDeMas.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(raiz.resolve(".oop-protocol/escalations")).doesNotExist();
    }

    @Test
    void unRechazoTambienQuedaEnLaBitacora() throws IOException {
        escalar(Map.of("reason", "", "proposedChange", PROPUESTA));

        List<String> lineas = Files.readAllLines(raiz.resolve(".oop-protocol/audit.jsonl"));
        assertThat(lineas.getLast()).contains("\"op\":\"escalate\"").contains("\"status\":\"rejected\"");
    }
}
