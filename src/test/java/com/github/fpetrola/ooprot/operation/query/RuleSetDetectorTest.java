package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.rules.ReglaDePrueba;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.workspace.Workspace;

/** El conjunto de reglas se presenta a {@code smells} como un detector (D-041). */
class RuleSetDetectorTest {

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void tusLibros() {
        workspace = Workspace.at(new Dominios(raiz).con("tuslibros"));
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void cadaViolacionDeLasReglasEsUnHallazgoConSuSugerencia() {
        ReglaDePrueba regla = new ReglaDePrueba("PRUEBA", Severity.ERROR, tipo -> List.of(tipo.violation(
                        new ReglaDePrueba("PRUEBA", Severity.ERROR, otro -> List.of()).description(), "motivo")
                .withSubcode("SUB").inMember("cobrar/1").suggesting("defineMessage", "Carrito", "pista")));

        Respuesta respuesta = smells(new RuleSet(List.of(regla), List.of(), List.of()), "Cajero");

        assertThat(respuesta.lista("smells")).singleElement().satisfies(smell -> assertThat(smell)
                .containsEntry("smell", "PRUEBA").containsEntry("subcode", "SUB").containsEntry("member", "cobrar/1")
                .containsEntry("reason", "motivo")
                .containsEntry("evidence", List.of(Map.of("class", "com.empresa.proyecto.domain.Cajero")))
                .containsEntry("suggestion", Map.of("refactoring", "defineMessage", "target", "Carrito", "hint", "pista")));
    }

    @Test
    void sinViolacionesNoHayHallazgos() {
        assertThat(smells(RuleSet.none(), "Cajero").lista("smells")).isEmpty();
    }

    @Test
    void unaReglaQueNoResuelveEsUnresolvedTypeConUnRequiredNeutro() {
        ReglaDePrueba sinResolver = new ReglaDePrueba("SIN_RESOLVER", Severity.ERROR,
                tipo -> tipo.resolved(tipo.declaredTypes().get(0), () -> {
                    throw new IllegalStateException("el solver no pudo");
                }));

        Respuesta respuesta = smells(new RuleSet(List.of(sinResolver), List.of(), List.of()), "Cajero");

        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "UNRESOLVED_TYPE");
        assertThat((String) respuesta.campos().get("required")).contains("escalate");
    }

    private Respuesta smells(RuleSet reglas, String clase) {
        return Respuesta.de(new Smells(List.of(new RuleSetDetector(reglas)))
                .execute(workspace, new OperationRequest(Map.of("class", clase))));
    }
}
