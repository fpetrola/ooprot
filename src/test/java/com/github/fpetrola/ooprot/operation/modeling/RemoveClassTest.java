package com.github.fpetrola.ooprot.operation.modeling;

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
import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.control.ValidateSession;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code removeClass} (D-166, tramo 12b, E-175): quita del dominio una clase o un rol que nadie usa. Precondiciones
 * {@code CLASS_NOT_FOUND}, {@code ROLE_WITH_IMPLEMENTORS} y {@code REFERENCED} (con los usos en todo {@code src/}, como
 * {@code removeMethod}); una clase con deuda se puede quitar (quitar deuda está siempre permitido). La bitácora guarda
 * el fuente completo borrado. Cada rechazo deja {@code src/} igual.
 */
class RemoveClassTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private void abrir() {
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    private Respuesta quitar(String clase) {
        return escritor.ejecutar(new RemoveClass(), Map.of("class", clase));
    }

    private Respuesta rechazoSinEscribir(String clase) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = quitar(clase);
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected")
                .containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static Object subcodigo(Respuesta respuesta) {
        return respuesta.lista("violations").getFirst().get("subcode");
    }

    private Respuesta validar() {
        return Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                .execute(workspace, new OperationRequest(Map.of())));
    }

    @Test
    void quitaUnaClaseQueNadieUsaYLaBitacoraGuardaSuFuente() throws IOException {
        new Dominios(raiz).con("roles");
        abrir();
        String fuente = escritor.fuente("Carrito");

        Respuesta respuesta = quitar("Carrito");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Carrito.java"));
        assertThat(escritor.fuente("Carrito")).isEmpty();
        assertThat(respuesta.mapa("removed")).containsEntry("class", "com.empresa.proyecto.domain.Carrito")
                .containsEntry("source", fuente);
        assertThat(Files.readString(workspace.protocolFile("audit.jsonl"))).contains("\"removed\"")
                .contains("Junta los precios de lo que un cliente quiere comprar.");
        assertThat(validar().campos()).as("la clase quitada no queda pendiente ni es OUT_OF_CHANNEL")
                .containsEntry("status", "ok");
    }

    @Test
    void unaClaseQueNoEstaEsClassNotFound() {
        new Dominios(raiz).con("roles");
        abrir();

        assertThat(subcodigo(rechazoSinEscribir("Caja"))).isEqualTo("CLASS_NOT_FOUND");
    }

    @Test
    void unaClaseReferenciadaEnElDominioEsReferencedConCadaUso() {
        new Dominios(raiz).con("roles");
        abrir();

        Respuesta respuesta = rechazoSinEscribir("ValeDeRegalo");

        assertThat(subcodigo(respuesta)).isEqualTo("REFERENCED");
        assertThat(respuesta.lista("violations").getFirst().get("evidence").toString()).contains("Cliente:");
    }

    @Test
    void unaClaseUsadaPorLosTestsDelProyectoEsReferenced() throws IOException {
        new Dominios(raiz).con("roles");
        Path test = raiz.resolve("src/test/java/com/empresa/proyecto/domain/TarjetaTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, """
                package com.empresa.proyecto.domain;

                class TarjetaTest {
                    void admite() {
                        new Tarjeta(Dinero.CERO);
                    }
                }
                """);
        abrir();

        Respuesta respuesta = rechazoSinEscribir("Tarjeta");

        assertThat(subcodigo(respuesta)).isEqualTo("REFERENCED");
        assertThat(respuesta.lista("violations").getFirst().get("evidence").toString())
                .contains("src/test/java/com/empresa/proyecto/domain/TarjetaTest.java:5");
    }

    @Test
    void unRolConImplementadoresEsRoleWithImplementors() {
        new Dominios(raiz).con("medios-con-condicional");
        abrir();

        Respuesta respuesta = rechazoSinEscribir("MedioDePago");

        assertThat(subcodigo(respuesta)).isEqualTo("ROLE_WITH_IMPLEMENTORS");
        assertThat(respuesta.lista("violations").getFirst().get("evidence").toString()).contains("Efectivo");
    }

    @Test
    void unRolSinImplementadoresNiUsosSeQuita() {
        new Dominios(raiz).con("roles");
        abrir();

        assertThat(quitar("MedioDePago").campos()).containsEntry("status", "applied");
    }

    @Test
    void unaClaseConDeudaSeQuita() {
        new Dominios(raiz).con("medios-con-condicional");
        abrir();

        Respuesta respuesta = quitar("Cajero");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Cajero")).isEmpty();
    }

    @Test
    void losUsosDentroDeSuPropiaDeclaracionNoLaRetienen() {
        Dominios dominios = new Dominios(raiz);
        dominios.con("roles");
        dominios.conFuente("Contador.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Cuenta las visitas de la tienda.
                 */
                public final class Contador {

                    public static final Contador CERO = new Contador(0);

                    private final int visitas;

                    public Contador(int visitas) {
                        this.visitas = visitas;
                    }

                    public Contador siguiente() {
                        return new Contador(visitas + 1);
                    }
                }
                """);
        abrir();

        assertThat(quitar("Contador").campos()).containsEntry("status", "applied");
    }
}
