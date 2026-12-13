package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.polymorphism.AddImplementor;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code generalizeCollaborator} (Fase 9): el tipo de un colaborador pasa de la clase concreta al rol que implementa; el
 * parámetro del constructor que lo asigna también. Los puntos de llamada no cambian. Si el tipo no implementa el rol o
 * el campo se usa para algo más que enviarle mensajes del rol, {@code PRECONDITION_FAILED} con la evidencia.
 */
class GeneralizeCollaboratorTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @BeforeEach
    void medios() {
        new Dominios(raiz).con("roles");
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    private Respuesta generalizar(String clase, String campo, String rol) {
        return escritor.ejecutar(new GeneralizeCollaborator(), Map.of("class", clase, "field", campo, "role", rol));
    }

    private void valeComoMedioDePago() {
        Respuesta respuesta = escritor.ejecutar(new AddImplementor(), Map.of("role", "MedioDePago", "class", "ValeDeRegalo",
                "implementations", List.of(Map.of("selector", "admite", "body", "return saldo.cubre(importe);"))));
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
    }

    private void clienteQueSoloLePideMensajesDelRol() {
        Respuesta borrado = escritor.ejecutar(new RemoveMethod(), Map.of("class", "Cliente", "selector", "puedePagar"));
        Respuesta nuevo = escritor.ejecutar(new DefineMessage(), Map.of("class", "Cliente", "selector", "puedePagar",
                "params", List.of(Map.of("name", "importe", "type", "Dinero")), "returnType", "boolean",
                "body", "return medioPreferido.admite(importe);", "visibility", "public"));
        assertThat(borrado.campos()).as(borrado.campos().toString()).containsEntry("status", "applied");
        assertThat(nuevo.campos()).as(nuevo.campos().toString()).containsEntry("status", "applied");
    }

    private static Object subcodigo(Respuesta respuesta) {
        return respuesta.lista("violations").getFirst().get("subcode");
    }

    @Test
    void cambiaElTipoDelCampoYDelParametroDelConstructor() {
        valeComoMedioDePago();
        clienteQueSoloLePideMensajesDelRol();

        Respuesta respuesta = generalizar("Cliente", "medioPreferido", "MedioDePago");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Cliente.java"));
        assertThat(escritor.fuente("Cliente")).contains("private final MedioDePago medioPreferido;",
                "public Cliente(MedioDePago medioPreferido)").doesNotContain("ValeDeRegalo");
    }

    @Test
    void siElTipoNoImplementaElRolNoSeGeneraliza() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = generalizar("Cliente", "medioPreferido", "MedioDePago");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("NOT_AN_IMPLEMENTOR");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void siElCampoRecibeMensajesQueNoSonDelRolNoSeGeneralizaYDiceCuales() {
        valeComoMedioDePago();

        Respuesta respuesta = generalizar("Cliente", "medioPreferido", "MedioDePago");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("FIELD_USED_BEYOND_ROLE");
        assertThat(respuesta.lista("evidence").getFirst().get("items").toString()).contains("saldoTrasPagar");
    }

    @Test
    void siElCampoSePasaComoArgumentoTampoco() {
        valeComoMedioDePago();
        escritor.ejecutar(new RemoveMethod(), Map.of("class", "Cliente", "selector", "puedePagar"));
        Respuesta mensaje = escritor.ejecutar(new DefineMessage(), Map.of("class", "Cliente", "selector", "cubreElSaldo",
                "params", List.of(Map.of("name", "otro", "type", "ValeDeRegalo")), "returnType", "boolean",
                "body", "return otro.equals(medioPreferido);", "visibility", "public"));

        Respuesta respuesta = generalizar("Cliente", "medioPreferido", "MedioDePago");

        assertThat(mensaje.campos()).as(mensaje.campos().toString()).containsEntry("status", "applied");
        assertThat(subcodigo(respuesta)).isEqualTo("FIELD_USED_BEYOND_ROLE");
    }

    @Test
    void unCampoQueYaEsDelRolOUnCampoOUnaClaseQueNoExisten() {
        valeComoMedioDePago();
        clienteQueSoloLePideMensajesDelRol();
        generalizar("Cliente", "medioPreferido", "MedioDePago");

        assertThat(subcodigo(generalizar("Cliente", "medioPreferido", "MedioDePago"))).isEqualTo("ALREADY_GENERALIZED");
        assertThat(subcodigo(generalizar("Cliente", "tarjeta", "MedioDePago"))).isEqualTo("FIELD_NOT_FOUND");
        assertThat(subcodigo(generalizar("Socio", "medioPreferido", "MedioDePago"))).isEqualTo("CLASS_NOT_FOUND");
        assertThat(subcodigo(generalizar("Cliente", "medioPreferido", "Pagador"))).isEqualTo("ROLE_NOT_FOUND");
        assertThat(subcodigo(generalizar("Cliente", "medioPreferido", "Tarjeta"))).isEqualTo("NOT_A_ROLE");
    }

    @Test
    void unaColeccionNoSeGeneraliza() {
        Respuesta respuesta = generalizar("Carrito", "precios", "MedioDePago");

        assertThat(subcodigo(respuesta)).isEqualTo("NOT_AN_IMPLEMENTOR");
    }
}
