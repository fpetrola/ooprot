package com.github.fpetrola.ooprot.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejected;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Timings;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class OperationJournalTest {

    private static final OperationId DEFINE_CONCEPT = new OperationId("defineConcept");
    private static final Instant INSTANTE = Instant.parse("2026-12-12T10:15:30Z");

    @TempDir
    Path raiz;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void cadaOperacionAplicadaORechazadaAgregaUnaLineaJson() throws IOException {
        Path archivo = raiz.resolve(".oop-protocol/audit.jsonl");
        OperationJournal bitacora = new OperationJournal(archivo);
        Timings tiempos = Timings.none().with("parse", Duration.ofMillis(2)).with("compile", Duration.ofMillis(90));
        UUID primera = UUID.randomUUID();

        bitacora.append(new JournalEntry(primera, INSTANTE, Map.of("name", "Catalogo"),
                new Applied(DEFINE_CONCEPT, List.of("src/main/java/x/Catalogo.java"), tiempos), tiempos));
        bitacora.append(new JournalEntry(UUID.randomUUID(), INSTANTE.plusSeconds(1),
                Map.of("name", "Carrito"),
                new Rejected(DEFINE_CONCEPT, List.of(Rejection.of(RuleId.PRECONDITION_FAILED, "ya existe"))),
                Timings.none().with("parse", Duration.ofMillis(1))));

        List<String> lineas = Files.readAllLines(archivo);
        assertThat(lineas).hasSize(2);
        JsonNode aplicada = json.readTree(lineas.get(0));
        assertThat(aplicada.path("opId").asString()).isEqualTo(primera.toString());
        assertThat(aplicada.path("at").asString()).isEqualTo("2026-12-12T10:15:30Z");
        assertThat(aplicada.path("op").asString()).isEqualTo("defineConcept");
        assertThat(aplicada.path("args").path("name").asString()).isEqualTo("Catalogo");
        assertThat(aplicada.path("status").asString()).isEqualTo("applied");
        assertThat(aplicada.path("rule").isNull()).isTrue();
        assertThat(aplicada.path("files").get(0).asString()).isEqualTo("src/main/java/x/Catalogo.java");
        assertThat(aplicada.path("timings").path("compile").asLong()).isEqualTo(90);

        JsonNode rechazada = json.readTree(lineas.get(1));
        assertThat(rechazada.path("status").asString()).isEqualTo("rejected");
        assertThat(rechazada.path("rule").asString()).isEqualTo("PRECONDITION_FAILED");
        assertThat(rechazada.path("args").path("name").asString()).isEqualTo("Carrito");
        assertThat(rechazada.path("files").isEmpty()).isTrue();
        assertThat(rechazada.path("timings").path("parse").asLong()).isEqualTo(1);
    }

    @Test
    void lasLineasPreviasNoSeTocan() throws IOException {
        Path archivo = raiz.resolve("audit.jsonl");
        Files.writeString(archivo, "{\"previa\":true}\n");

        new OperationJournal(archivo).append(new JournalEntry(UUID.randomUUID(), INSTANTE, Map.of(),
                new Rejected(DEFINE_CONCEPT, List.of(Rejection.of(RuleId.INVALID_INPUT, "x"))), Timings.none()));

        assertThat(Files.readAllLines(archivo)).hasSize(2).first().isEqualTo("{\"previa\":true}");
    }

    @Test
    void alCrearLaBitacoraSincronizaSuDirectorioYElQueLoContiene() {
        Path archivo = raiz.resolve(".oop-protocol/audit.jsonl");
        List<Path> sincronizados = new ArrayList<>();
        OperationJournal bitacora = new OperationJournal(archivo, sincronizados::add);

        bitacora.append(rechazo());
        assertThat(sincronizados).containsExactly(raiz.resolve(".oop-protocol"), raiz);

        bitacora.append(rechazo());
        assertThat(sincronizados).as("una línea más no cambia el directorio").hasSize(2);
    }

    @Test
    void conElDirectorioYaCreadoSoloSincronizaEseDirectorio() throws IOException {
        Files.createDirectories(raiz.resolve(".oop-protocol"));
        List<Path> sincronizados = new ArrayList<>();

        new OperationJournal(raiz.resolve(".oop-protocol/audit.jsonl"), sincronizados::add).append(rechazo());

        assertThat(sincronizados).containsExactly(raiz.resolve(".oop-protocol"));
    }

    private static JournalEntry rechazo() {
        return new JournalEntry(UUID.randomUUID(), INSTANTE, Map.of(),
                new Rejected(DEFINE_CONCEPT, List.of(Rejection.of(RuleId.INVALID_INPUT, "x"))), Timings.none());
    }

    @Test
    void unaEscrituraAplicadaRegistraLasMetricasAntesYDespues() throws IOException {
        Path archivo = raiz.resolve("audit.jsonl");
        Map<String, Map<String, Object>> despues = Map.of("x.Catalogo", Map.of("wmc", 2, "atfd", 0));

        new OperationJournal(archivo).append(new JournalEntry(UUID.randomUUID(), INSTANTE, Map.of(),
                new Applied(DEFINE_CONCEPT, List.of("src/main/java/x/Catalogo.java"), Map.of(), despues, Timings.none()),
                Timings.none()));

        JsonNode linea = json.readTree(Files.readAllLines(archivo).getFirst());
        assertThat(linea.path("metrics").path("before").isEmpty()).isTrue();
        assertThat(linea.path("metrics").path("after").path("x.Catalogo").path("wmc").asInt()).isEqualTo(2);
    }

    @Test
    void unRechazoNoTieneMetricas() throws IOException {
        Path archivo = raiz.resolve("audit.jsonl");

        new OperationJournal(archivo).append(rechazo());

        assertThat(json.readTree(Files.readAllLines(archivo).getFirst()).has("metrics")).isFalse();
    }

    /** Las señales que no bloquearon (advertencias, revisiones humanas) quedan en la bitácora (Fase 5). */
    @Test
    void lasSenalesDeUnaEscrituraAplicadaQuedanEnLaBitacora() throws IOException {
        Path archivo = raiz.resolve(".oop-protocol/audit.jsonl");
        Rejection senal = Rejection.of(new RuleId("ANTI_FRAGMENTATION"), "Pasos triviales.")
                .withSeverity(com.github.fpetrola.ooprot.outcome.Severity.HUMAN_REVIEW).withSubcode("TRIVIAL_PRIVATE_METHODS");

        new OperationJournal(archivo).append(new JournalEntry(UUID.randomUUID(), INSTANTE, Map.of(),
                new Applied(DEFINE_CONCEPT, List.of("a.java"), Map.of(), Map.of(), Timings.none(), List.of(senal)),
                Timings.none()));
        new OperationJournal(archivo).append(new JournalEntry(UUID.randomUUID(), INSTANTE, Map.of(),
                new Applied(DEFINE_CONCEPT, List.of("b.java"), Timings.none()), Timings.none()));

        List<String> lineas = Files.readAllLines(archivo);
        JsonNode conSenal = json.readTree(lineas.get(0));
        assertThat(conSenal.path("signals")).hasSize(1);
        assertThat(conSenal.path("signals").get(0).path("rule").asString()).isEqualTo("ANTI_FRAGMENTATION");
        assertThat(conSenal.path("signals").get(0).path("severity").asString()).isEqualTo("human_review");
        assertThat(conSenal.path("signals").get(0).path("subcode").asString()).isEqualTo("TRIVIAL_PRIVATE_METHODS");
        assertThat(json.readTree(lineas.get(1)).has("signals")).isFalse();
    }
}
