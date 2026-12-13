package com.github.fpetrola.ooprot.operation.control;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.modeling.DefineConcept;
import com.github.fpetrola.ooprot.operation.polymorphism.AddImplementor;
import com.github.fpetrola.ooprot.operation.polymorphism.DefineRole;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code validateSession} con roles (Fase 9): un rol tocado con menos de dos implementadores, que no es un puerto
 * aprobado, no deja cerrar la sesión ({@code SINGLE_IMPLEMENTOR_ROLE} en {@code violations}); durante la sesión no
 * bloquea ninguna escritura (el rol queda "pendiente"). Un estado sin datos creado sin mensajes queda completo cuando
 * cumple el rol.
 */
class ValidateSessionConRolesTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;
    private final ValidateSession validar = new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()));

    private void abrir(String config) throws IOException {
        new Dominios(raiz).con("roles");
        if (config != null) {
            Files.createDirectories(raiz.resolve(".oop-protocol"));
            Files.writeString(raiz.resolve(".oop-protocol/config.json"), config);
        }
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private Respuesta validar() {
        return Respuesta.de(validar.execute(workspace, new OperationRequest(Map.of())));
    }

    private Respuesta aplicado(Respuesta respuesta) {
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        return respuesta;
    }

    private void rolPromocion() {
        aplicado(escritor.ejecutar(new DefineRole(), Map.of("name", "Promocion", "responsibility",
                "Rebaja el total de una compra.", "messages", List.of(Map.of("selector", "aplicarA",
                        "params", List.of(Map.of("name", "total", "type", "Dinero")), "returnType", "Dinero")))));
    }

    private void implementador(String nombre, String responsabilidad, List<Object> colaboradores, String cuerpo) {
        aplicado(escritor.ejecutar(new DefineConcept(), Map.of("name", nombre, "responsibility", responsabilidad,
                "collaborators", colaboradores)));
        aplicado(escritor.ejecutar(new AddImplementor(), Map.of("role", "Promocion", "class", nombre,
                "implementations", List.of(Map.of("selector", "aplicarA", "body", cuerpo)))));
    }

    @Test
    void unRolConUnSoloImplementadorNoCierraLaSesion() throws IOException {
        abrir(null);
        rolPromocion();
        implementador("Bonificacion", "Suma un monto fijo al total.", List.of(Map.of("name", "monto", "type", "Dinero")),
                "return total.sumar(monto);");

        Respuesta respuesta = validar();

        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "SINGLE_IMPLEMENTOR_ROLE");
        assertThat(respuesta.lista("violations")).anySatisfy(violacion -> assertThat(violacion)
                .containsEntry("rule", "SINGLE_IMPLEMENTOR_ROLE").containsEntry("subcode", "TOO_FEW_IMPLEMENTORS"));
        assertThat(workspace.journal().session().touched()).contains("com.empresa.proyecto.domain.Promocion");
    }

    @Test
    void conDosImplementadoresCierraYUnEstadoSinDatosQuedaCompleto() throws IOException {
        abrir(null);
        rolPromocion();
        implementador("Bonificacion", "Suma un monto fijo al total.", List.of(Map.of("name", "monto", "type", "Dinero")),
                "return total.sumar(monto);");
        implementador("PrecioDeLista", "Cobra el total sin cambios.", List.of(), "return total.sumar(Dinero.CERO);");

        Respuesta respuesta = validar();

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "ok")
                .containsEntry("session", "closed");
    }

    @Test
    void unPuertoAprobadoSinImplementadoresCierra() throws IOException {
        abrir("{\"roles\": {\"approvedPorts\": [\"Reloj\"]}}");
        aplicado(escritor.ejecutar(new DefineRole(), Map.of("name", "Reloj", "responsibility", "Da la hora actual.",
                "port", true, "messages", List.of(Map.of("selector", "ahora", "params", List.of(), "returnType", "Instant")))));

        Respuesta respuesta = validar();

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "ok");
    }

    @Test
    void unRolNoTocadoEnLaSesionNoSeEvalua() throws IOException {
        abrir(null);
        aplicado(escritor.ejecutar(new DefineConcept(), Map.of("name", "Caja", "responsibility", "Guarda el efectivo del día.",
                "collaborators", List.of(Map.of("name", "efectivo", "type", "Dinero")),
                "messages", List.of(Map.of("selector", "alcanzaPara", "params", List.of("Dinero"), "returnType", "boolean",
                        "body", "return efectivo.cubre(dinero);")))));

        Respuesta respuesta = validar();

        assertThat(respuesta.campos()).as("MedioDePago (fixture, sin implementadores) no se tocó: " + respuesta.campos())
                .containsEntry("status", "ok");
    }
}
