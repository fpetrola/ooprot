package com.github.fpetrola.ooprot.operation.control;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.audit.JournalEntry;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.modeling.DefineConcept;
import com.github.fpetrola.ooprot.operation.modeling.DefineValueObject;
import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Timings;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code validateSession} (Fase 5): valida las clases tocadas desde el último cierre y, si todo cumple, cierra la
 * sesión. Reevalúa todas las reglas del perfil sobre las clases tocadas, exige que cada concepto tenga mensajes
 * ({@code INCOMPLETE_CONCEPT}) y devuelve las señales que no bloquean.
 */
class ValidateSessionTest {

    private static final String PAQUETE = "com.empresa.proyecto.domain.";

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;
    private final ValidateSession validar = new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()));

    @BeforeEach
    void abrir() {
        new Dominios(raiz);
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta validar() {
        return validar(Map.of());
    }

    private Respuesta validar(Map<String, Object> argumentos) {
        return Respuesta.de(validar.execute(workspace, new OperationRequest(argumentos)));
    }

    @Test
    void unaSesionSinEscriturasCierraSinClasesTocadas() {
        Respuesta respuesta = validar();

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.campos()).containsEntry("op", "validateSession").containsEntry("status", "ok")
                .containsEntry("touched", List.of()).containsEntry("session", "closed");
    }

    @Test
    void despuesDeModelarCierraConLasClasesTocadasYVaciaLaSesion() {
        modelarDineroYCatalogo();

        Respuesta primera = validar();
        Respuesta segunda = validar();

        assertThat(primera.campos()).as(primera.campos().toString()).containsEntry("status", "ok")
                .containsEntry("touched", List.of(PAQUETE + "Catalogo", PAQUETE + "Dinero"))
                .containsEntry("session", "closed");
        // Tramo 12c (D-165): sin aplicación ni tests que los usen, Catalogo y Dinero.sumar son inalcanzables; solo eso.
        assertThat(primera.lista("signals")).extracting(senal -> senal.get("rule") + "/" + senal.get("subcode"))
                .containsExactly("UNREACHABLE/CONCEPT", "UNREACHABLE/MESSAGE");
        assertThat(segunda.campos()).containsEntry("touched", List.of());
        assertThat(workspace.journal().session().touched()).isEmpty();
    }

    @Test
    void unConceptoTocadoSinMensajesPublicosRechazaConIncompleteConcept() {
        Respuesta caja = definirCajaSinMensajes();

        Respuesta respuesta = validar();

        assertThat(caja.campos()).as(caja.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(respuesta.lista("violations").getFirst()).containsEntry("subcode", "INCOMPLETE_CONCEPT");
        assertThat(String.valueOf(respuesta.campos().get("required"))).contains("defineMessage(Caja");
        assertThat(workspace.journal().session().touched()).containsExactly(PAQUETE + "Caja", PAQUETE + "Cobro");
    }

    /**
     * Reevalúa todas las reglas sobre lo tocado: un archivo editado por fuera del servidor después de escribirlo
     * (un getter agregado a mano) no cierra la sesión, y vienen todas las violaciones.
     */
    @Test
    void reevaluaTodasLasReglasSobreLasClasesTocadasYDevuelveTodasLasViolaciones() throws IOException {
        modelarDineroYCatalogo();
        Path catalogo = raiz.resolve(Dominios.DIRECTORIO_DEL_DOMINIO).resolve("Catalogo.java");
        String fuente = Files.readString(catalogo);
        Files.writeString(catalogo, fuente.substring(0, fuente.lastIndexOf('}'))
                + "    public Map<Libro, Dinero> getPrecios() {\n        return precios;\n    }\n}\n");
        definirCajaSinMensajes();

        Respuesta respuesta = validar();

        assertThat(respuesta.campos()).containsEntry("status", "rejected");
        assertThat(respuesta.lista("violations")).extracting(violacion -> violacion.get("rule") + "/" + violacion.get("subcode"))
                .contains("PRECONDITION_FAILED/INCOMPLETE_CONCEPT", "RESERVED_SELECTOR/RESERVED_PREFIX");
        assertThat(workspace.journal().session().touched()).contains(PAQUETE + "Catalogo", PAQUETE + "Caja");
    }

    /** Las violaciones que no bloquean (revisión humana) no impiden cerrar: viajan en {@code signals[]}. */
    @Test
    void lasSenalesNoBloqueantesViajanEnLaRespuestaOk(@TempDir Path otraRaiz) {
        new Dominios(otraRaiz).con("composed-method");
        try (Workspace conPasos = Workspace.at(otraRaiz)) {
            tocar(conPasos, PAQUETE + "Deposito");

            Respuesta respuesta = Respuesta.de(validar.execute(conPasos, new OperationRequest(Map.of())));

            assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "ok")
                    .containsEntry("touched", List.of(PAQUETE + "Deposito"));
            // Tramo 12c (D-165): el fixture no tiene quien construya Deposito (UNREACHABLE es una señal aparte).
            assertThat(respuesta.lista("signals")).extracting(senal -> senal.get("rule") + "/" + senal.get("subcode"))
                    .containsExactly("ANTI_FRAGMENTATION/TRIVIAL_PRIVATE_METHODS", "UNREACHABLE/CONCEPT");
            assertThat(respuesta.lista("signals").getFirst()).containsEntry("severity", "human_review");
        }
    }

    @Test
    void cadaValidacionQuedaEnLaBitacoraYLaSesionSobreviveAlReinicio() throws IOException {
        definirCajaSinMensajes();
        validar();
        workspace.close();

        try (Workspace reabierto = Workspace.at(raiz)) {
            assertThat(reabierto.journal().session().touched()).containsExactly(PAQUETE + "Caja", PAQUETE + "Cobro");
        }
        List<String> lineas = Files.readAllLines(raiz.resolve(".oop-protocol/audit.jsonl"));
        assertThat(lineas.getLast()).contains("\"op\":\"validateSession\"").contains("\"status\":\"rejected\"")
                .contains("\"rule\":\"PRECONDITION_FAILED\"");
        workspace = Workspace.at(raiz);
    }

    @Test
    void laSesionCerradaSobreviveAlReinicio() {
        modelarDineroYCatalogo();
        validar();
        workspace.close();

        workspace = Workspace.at(raiz);

        assertThat(workspace.journal().session().touched()).isEmpty();
    }

    /**
     * Falla cerrado (E-089, D-085): si la línea de una escritura quedó ilegible, la sesión no sabe qué tocó esa
     * escritura. {@code validateSession} evalúa todo el dominio, no solo lo que la sesión conoce, y el cierre
     * ({@code scope: "domain"}) es el punto de corte desde el que la sesión vuelve a conocerse.
     */
    @Test
    void conUnaLineaIlegibleEnLaBitacoraValidaTodoElDominio() throws IOException {
        definirCajaSinMensajes();
        workspace.close();
        Path bitacora = raiz.resolve(".oop-protocol/audit.jsonl");
        List<String> lineas = Files.readAllLines(bitacora);
        String cortada = lineas.getLast().substring(0, lineas.getLast().length() / 2);
        Files.write(bitacora, java.util.stream.Stream.concat(lineas.subList(0, lineas.size() - 1).stream(),
                java.util.stream.Stream.of(cortada)).toList());
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);

        assertThat(workspace.journal().session().touched()).containsExactly(PAQUETE + "Cobro");
        assertThat(workspace.journal().session().isKnown()).isFalse();
        Respuesta rechazo = validar();
        assertThat(rechazo.campos()).as(rechazo.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(rechazo.lista("violations").getFirst()).containsEntry("subcode", "INCOMPLETE_CONCEPT");

        Respuesta mensaje = escritor.ejecutar(new DefineMessage(), Map.of("class", "Caja", "selector", "cobrar",
                "params", List.of("Cobro"), "returnType", "void", "body", "cobros.add(cobro);", "visibility", "public"));
        assertThat(mensaje.campos()).as(mensaje.campos().toString()).containsEntry("status", "applied");
        Respuesta cierre = validar();

        assertThat(cierre.campos()).as(cierre.campos().toString()).containsEntry("status", "ok")
                .containsEntry("scope", "domain");
        assertThat(cierre.campos().get("touched").toString()).contains(PAQUETE + "Caja", PAQUETE + "Cobro");
        assertThat(workspace.journal().session().isKnown()).isTrue();
        assertThat(workspace.journal().session().touched()).isEmpty();
        workspace.close();
        workspace = Workspace.at(raiz);
        assertThat(workspace.journal().session().isKnown()).isTrue();
        assertThat(workspace.journal().session().touched()).isEmpty();
    }

    @Test
    void unArgumentoNoDeclaradoEsEntradaInvalidaYNoCierraLaSesion() {
        modelarDineroYCatalogo();

        Respuesta respuesta = validar(Map.of("forzar", true));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(workspace.journal().session().touched()).hasSize(2);
    }

    /** Un concepto que se puede escribir sin mensajes (la sesión lo permite) pero no cerrar así. */
    private Respuesta definirCajaSinMensajes() {
        Respuesta cobro = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Cobro",
                "fields", List.of(Map.of("name", "centavos", "type", "long")), "invariants", List.of("centavos > 0"),
                "operations", List.of(Map.of("selector", "superaA", "params", List.of(Map.of("name", "tope", "type", "long")),
                        "returnType", "boolean", "body", "return centavos > tope;"))));
        assertThat(cobro.campos()).as(cobro.campos().toString()).containsEntry("status", "applied");
        return escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja", "responsibility", "Cuenta los cobros del día.",
                "collaborators", List.of(Map.of("name", "cobros", "type", "List<Cobro>", "internal", true)),
                "messages", List.of()));
    }

    private void modelarDineroYCatalogo() {
        Respuesta dinero = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Dinero",
                "fields", List.of(Map.of("name", "monto", "type", "BigDecimal")), "invariants", List.of("monto.signum() >= 0"),
                "operations", List.of(Map.of("selector", "sumar", "params", List.of(Map.of("name", "otro", "type", "Dinero")),
                        "returnType", "Dinero", "body", "return new Dinero(monto.add(otro.monto));"))));
        Respuesta libro = escritor.ejecutar(new DefineValueObject(), Map.of("name", "Libro",
                "fields", List.of(Map.of("name", "isbn", "type", "String")), "invariants", List.of("!isbn.isBlank()"),
                "operations", List.of(Map.of("selector", "esDeLaEditorial", "params", List.of(Map.of("name", "prefijo",
                        "type", "String")), "returnType", "boolean", "body", "return isbn.startsWith(prefijo);"))));
        Respuesta catalogo = escritor.ejecutar(new DefineConcept(), Map.of("name", "Catalogo",
                "responsibility", "Conoce el precio de cada libro que vende la librería.",
                "collaborators", List.of(Map.of("name", "precios", "type", "Map<Libro, Dinero>", "internal", true)),
                "messages", List.of(Map.of("selector", "registrar", "params", List.of("Libro", Map.of("name", "precio",
                        "type", "Dinero")), "returnType", "void", "body", "precios.put(libro, precio);"))));
        assertThat(List.of(dinero, libro, catalogo)).allSatisfy(respuesta ->
                assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied"));
        Respuesta cierre = validar();
        assertThat(cierre.campos()).as(cierre.campos().toString()).containsEntry("status", "ok");
        // Se vuelve a tocar Dinero y Catalogo para que la sesión tenga dos clases.
        tocar(workspace, PAQUETE + "Dinero");
        tocar(workspace, PAQUETE + "Catalogo");
    }

    /** Una escritura aplicada sobre la clase, tal como la deja la bitácora: lo único que mira la sesión. */
    private static void tocar(Workspace sobre, String clase) {
        sobre.journal().append(new JournalEntry(UUID.randomUUID(), Instant.now(), Map.of(),
                new Applied(new OperationId("defineMessage"), List.of(), Map.of(), Map.of(clase, Map.of()), Timings.none()),
                Timings.none()));
    }
}
