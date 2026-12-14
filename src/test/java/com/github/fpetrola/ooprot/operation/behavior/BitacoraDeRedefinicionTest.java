package com.github.fpetrola.ooprot.operation.behavior;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

import tools.jackson.databind.json.JsonMapper;

/**
 * D-158: la línea de bitácora de {@code redefineMessage} guarda la intención, la razón y los dos cuerpos; la escritura
 * abre la sesión y {@code validateSession} informa {@code redefinitions[]} y, de las de {@code intent: change},
 * {@code behaviorChanges} (informativo, no bloquea).
 */
class BitacoraDeRedefinicionTest {

    private static final String ANTERIOR = "return limite.cubre(importe);";
    private static final String NUEVO = "return limite.cubre(importe.sumar(importe));";

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;
    private final JsonMapper json = JsonMapper.builder().build();

    @BeforeEach
    void roles() {
        new Dominios(raiz).con("roles");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta cambiar() {
        return escritor.ejecutar(new RedefineMessage(), Map.of("class", "Tarjeta", "method", "admite", "body", NUEVO,
                "intent", "change", "reason", "el banco retiene el doble"));
    }

    private Respuesta validar() {
        return Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                .execute(workspace, new OperationRequest(Map.of())));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ultimaLinea(String operacion) throws IOException {
        List<String> lineas = Files.readAllLines(raiz.resolve(".oop-protocol/audit.jsonl"));
        return lineas.reversed().stream().map(linea -> (Map<String, Object>) json.readValue(linea, Map.class))
                .filter(linea -> operacion.equals(linea.get("op"))).findFirst().orElseThrow();
    }

    @Test
    @SuppressWarnings("unchecked")
    void laBitacoraGuardaLaIntencionLaRazonYLosDosCuerpos() throws IOException {
        assertThat(cambiar().exito()).isTrue();

        Map<String, Object> linea = ultimaLinea("redefineMessage");
        Map<String, Object> redefinicion = (Map<String, Object>) linea.get("redefinition");
        assertThat(redefinicion).containsEntry("intent", "change").containsEntry("reason", "el banco retiene el doble");
        assertThat(redefinicion.get("previousBody").toString()).contains(ANTERIOR);
        assertThat(redefinicion.get("body").toString()).contains(NUEVO);
    }

    @Test
    void laRedefinicionAbreLaSesion() {
        Respuesta respuesta = cambiar();

        assertThat(respuesta.mapa("session")).containsEntry("open", true);
    }

    @Test
    void validateSessionInformaLasRedefinicionesYLosCambiosDeComportamiento() {
        cambiar();
        escritor.ejecutar(new RedefineMessage(), Map.of("class", "ValeDeRegalo", "method", "saldoTrasPagar", "body",
                "return importe.sumar(saldo);", "intent", "refactor"));

        Respuesta cierre = validar();

        assertThat(cierre.campos()).as(cierre.campos().toString()).containsEntry("status", "ok");
        assertThat(cierre.lista("redefinitions")).hasSize(2)
                .anySatisfy(redefinicion -> assertThat(redefinicion).containsEntry("class", "Tarjeta")
                        .containsEntry("method", "admite/1").containsEntry("intent", "change")
                        .containsEntry("reason", "el banco retiene el doble"))
                .anySatisfy(redefinicion -> assertThat(redefinicion).containsEntry("class", "ValeDeRegalo")
                        .containsEntry("intent", "refactor"));
        assertThat(cierre.lista("behaviorChanges")).singleElement()
                .satisfies(cambio -> assertThat(cambio).containsEntry("class", "Tarjeta"));
    }

    @Test
    void despuesDeCerrarLaSesionNoSeRepitenLasRedefiniciones() {
        cambiar();
        assertThat(validar().campos()).containsEntry("status", "ok");

        Respuesta segundo = validar();

        assertThat(segundo.campos()).doesNotContainKey("redefinitions").doesNotContainKey("behaviorChanges");
    }

    @Test
    void lasRedefinicionesSeReconstruyenDesdeLaBitacoraAlArrancar() {
        cambiar();
        workspace.close();
        workspace = Workspace.at(raiz);

        Respuesta cierre = validar();

        assertThat(cierre.lista("behaviorChanges")).singleElement()
                .satisfies(cambio -> assertThat(cambio).containsEntry("method", "admite/1"));
    }

    @Test
    void redefinirDosVecesElMismoMetodoSonDosLineas() {
        cambiar();
        escritor.ejecutar(new RedefineMessage(), Map.of("class", "Tarjeta", "method", "admite", "body", ANTERIOR,
                "intent", "change", "reason", "se vuelve atrás"));

        assertThat(validar().lista("redefinitions")).hasSize(2);
    }
}
