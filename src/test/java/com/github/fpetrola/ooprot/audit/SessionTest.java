package com.github.fpetrola.ooprot.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Rejected;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Timings;

/**
 * La sesión (Fase 5): las clases tocadas desde el último {@code validateSession} exitoso. Vive en memoria, se
 * alimenta de cada línea que se agrega a la bitácora y se reconstruye desde la bitácora al arrancar.
 */
class SessionTest {

    private static final OperationId DEFINE_CONCEPT = new OperationId("defineConcept");
    private static final OperationId VALIDATE_SESSION = new OperationId("validateSession");
    private static final String CARRITO = "com.empresa.proyecto.domain.Carrito";
    private static final String CAJERO = "com.empresa.proyecto.domain.Cajero";
    private static final String LIBRO = "com.empresa.proyecto.domain.Libro";

    @TempDir
    Path raiz;

    private Path archivo() {
        return raiz.resolve(".oop-protocol/audit.jsonl");
    }

    @Test
    void unaBitacoraNuevaEmpiezaConLaSesionVacia() {
        assertThat(new OperationJournal(archivo()).session().touched()).isEmpty();
    }

    @Test
    void lasClasesTocadasSeAcumulanConCadaEscrituraAplicadaYSeVacianConUnValidateSessionExitoso() {
        OperationJournal bitacora = new OperationJournal(archivo());

        bitacora.append(aplicada(CARRITO));
        bitacora.append(aplicada(CAJERO, CARRITO));
        bitacora.append(rechazada(LIBRO));
        List<String> antesDeValidar = bitacora.session().touched();
        bitacora.append(validacion(true, List.of(CAJERO, CARRITO)));

        assertThat(antesDeValidar).containsExactly(CAJERO, CARRITO);
        assertThat(bitacora.session().touched()).isEmpty();
    }

    @Test
    void unValidateSessionRechazadoNoCierraLaSesion() {
        OperationJournal bitacora = new OperationJournal(archivo());
        bitacora.append(aplicada(CARRITO));

        bitacora.append(validacion(false, List.of()));

        assertThat(bitacora.session().touched()).containsExactly(CARRITO);
    }

    /** Lo que se tocó mientras se validaba (no estaba en {@code touched}) sigue en la sesión. */
    @Test
    void elCierreSoloSacaLasClasesQueSeValidaron() {
        OperationJournal bitacora = new OperationJournal(archivo());
        bitacora.append(aplicada(CARRITO, CAJERO));

        bitacora.append(validacion(true, List.of(CARRITO)));

        assertThat(bitacora.session().touched()).containsExactly(CAJERO);
    }

    @Test
    void laSesionSeReconstruyeDesdeLaBitacoraAlArrancar() {
        OperationJournal primera = new OperationJournal(archivo());
        primera.append(aplicada(LIBRO));
        primera.append(validacion(true, List.of(LIBRO)));
        primera.append(aplicada(CARRITO));
        primera.append(aplicada(CAJERO));

        OperationJournal despuesDelReinicio = new OperationJournal(archivo());

        assertThat(despuesDelReinicio.session().touched()).containsExactly(CAJERO, CARRITO);
    }

    /**
     * Una línea que no se puede leer (cortada por una caída o editada) pudo tocar cualquier clase: la sesión queda
     * desconocida y falla cerrado (E-089, D-085). Lo que se lee igual se acumula.
     */
    @Test
    void unaLineaIlegibleDejaLaSesionDesconocida() throws IOException {
        new OperationJournal(archivo()).append(aplicada(CARRITO));
        Files.writeString(archivo(), "{\"opId\": \"cortada\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        new OperationJournal(archivo()).append(aplicada(CAJERO));

        Session sesion = new OperationJournal(archivo()).session();

        assertThat(sesion.isKnown()).isFalse();
        assertThat(sesion.touched()).containsExactly(CAJERO, CARRITO);
        assertThat(sesion.status()).containsEntry("open", true).containsEntry("pending", 2).containsEntry("known", false);
    }

    /** Un cierre parcial no alcanza para volver a conocerla: el validado pudo no incluir lo que tocó la línea perdida. */
    @Test
    void unCierreParcialNoVuelveAConocerLaSesion() throws IOException {
        Files.createDirectories(archivo().getParent());
        Files.writeString(archivo(), "basura\n", StandardCharsets.UTF_8);
        OperationJournal bitacora = new OperationJournal(archivo());
        bitacora.append(aplicada(CARRITO));

        bitacora.append(validacion(true, List.of(CARRITO)));

        assertThat(bitacora.session().isKnown()).isFalse();
        assertThat(new OperationJournal(archivo()).session().isKnown()).isFalse();
    }

    /** Un cierre de todo el dominio ({@code scope: "domain"}) es el punto de corte: desde ahí la sesión se conoce. */
    @Test
    void unCierreDeTodoElDominioEsElPuntoDeCorte() throws IOException {
        Files.createDirectories(archivo().getParent());
        Files.writeString(archivo(), "basura\n", StandardCharsets.UTF_8);
        OperationJournal bitacora = new OperationJournal(archivo());
        bitacora.append(aplicada(CARRITO));

        bitacora.append(validacionDelDominio(List.of(CAJERO, CARRITO)));
        bitacora.append(aplicada(LIBRO));

        assertThat(bitacora.session().isKnown()).isTrue();
        assertThat(bitacora.session().touched()).containsExactly(LIBRO);
        Session reconstruida = new OperationJournal(archivo()).session();
        assertThat(reconstruida.isKnown()).isTrue();
        assertThat(reconstruida.touched()).containsExactly(LIBRO);
    }

    @Test
    void elEstadoDiceSiLaSesionEstaAbiertaYCuantasClasesFaltanValidar() {
        OperationJournal bitacora = new OperationJournal(archivo());
        Map<String, Object> vacia = bitacora.session().status();
        bitacora.append(aplicada(CARRITO, CAJERO));

        assertThat(vacia).isEqualTo(Map.of("open", false, "pending", 0));
        assertThat(bitacora.session().status()).isEqualTo(Map.of("open", true, "pending", 2));
    }

    @Test
    void unaClaseBorradaTambienCuentaComoTocada() {
        OperationJournal bitacora = new OperationJournal(archivo());

        bitacora.append(new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of(),
                new Applied(DEFINE_CONCEPT, List.of("x.java"), Map.of(LIBRO, Map.of()), Map.of(), Timings.none()),
                Timings.none()));

        assertThat(bitacora.session().touched()).containsExactly(LIBRO);
    }

    private static JournalEntry aplicada(String... clases) {
        Map<String, Map<String, Object>> despues = new java.util.LinkedHashMap<>();
        for (String clase : clases) {
            despues.put(clase, Map.of("wmc", 1));
        }
        return new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of(),
                new Applied(DEFINE_CONCEPT, List.of("x.java"), Map.of(), despues, Timings.none()), Timings.none());
    }

    private static JournalEntry rechazada(String clase) {
        return new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of("name", clase),
                new Rejected(DEFINE_CONCEPT, List.of(Rejection.of(RuleId.COMPILE_FAILED, "no compila"))), Timings.none());
    }

    private static JournalEntry validacionDelDominio(List<String> tocadas) {
        return new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of(),
                new Ok(VALIDATE_SESSION, Map.of("touched", tocadas, "session", "closed", "scope", "domain")), Timings.none());
    }

    private static JournalEntry validacion(boolean exitosa, List<String> tocadas) {
        return new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of(), exitosa
                ? new Ok(VALIDATE_SESSION, Map.of("touched", tocadas, "session", "closed"))
                : new Rejected(VALIDATE_SESSION, List.of(Rejection.of(RuleId.PRECONDITION_FAILED, "incompleto")
                        .withSubcode("INCOMPLETE_CONCEPT"))), Timings.none());
    }
}
