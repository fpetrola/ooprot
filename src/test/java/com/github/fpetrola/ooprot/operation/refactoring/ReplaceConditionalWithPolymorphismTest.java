package com.github.fpetrola.ooprot.operation.refactoring;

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
 * {@code replaceConditionalWithPolymorphism} (Fase 9b, paso 11, D-117): hacia un rol existente, un {@code instanceof} o un
 * {@code switch} por patrón sobre el discriminador pasa a ser un mensaje nuevo del rol con una versión por implementador,
 * en una sola escritura. Lo que no se puede trasladar sin cambiar el comportamiento es {@code PRECONDITION_FAILED} y no
 * escribe nada. La equivalencia de comportamiento la fijan los casos {@code rcp_*} de {@code CasosDiferencialesTest}.
 */
class ReplaceConditionalWithPolymorphismTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

    private void dominio(String nombre) {
        new Dominios(raiz).con(nombre);
        workspace = Workspace.at(raiz);
        escritor = new Escritor(raiz, workspace);
    }

    @AfterEach
    void cerrar() {
        if (workspace != null) {
            workspace.close();
        }
    }

    private Respuesta reemplazar(Map<String, Object> argumentos) {
        return escritor.ejecutar(new ReplaceConditionalWithPolymorphism(), argumentos);
    }

    private Respuesta rechazoSinEscribir(Map<String, Object> argumentos) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = reemplazar(argumentos);
        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isFalse();
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    private String fuente(String clase) throws IOException {
        return Files.readString(raiz.resolve("src/main/java/com/empresa/proyecto/domain/" + clase + ".java"));
    }

    @Test
    void unInstanceofConVariableDePatronPasaAlRolYLaDeudaDelOtroMetodoNoBloqueaHastaCerrar() throws IOException {
        dominio("medios-con-condicional");

        Respuesta respuesta = reemplazar(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio",
                "roleName", "MedioDePago"));

        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isTrue();
        assertThat(respuesta.campos().get("files").toString()).contains("Cajero.java", "MedioDePago.java", "Tarjeta.java",
                "Efectivo.java", "ValeDeRegalo.java");
        assertThat(fuente("Cajero")).contains("return medio.cobrar(carrito, envio);").doesNotContain("instanceof");
        assertThat(fuente("MedioDePago")).contains("Dinero cobrar(Carrito carrito, Dinero envio);");
        assertThat(fuente("Tarjeta")).contains("@Override", "public Dinero cobrar(Carrito carrito, Dinero envio)",
                "return this.conRecargo(carrito.total());");
        assertThat(fuente("Efectivo")).contains("return carrito.total();");
        assertThat(fuente("ValeDeRegalo")).contains("return carrito.total().sumar(envio);");
        assertThat(respuesta.lista("next")).anySatisfy(paso -> assertThat(paso).containsEntry("operation",
                "validateSession"));
        assertThat(respuesta.lista("next")).as("el supuesto de no-nulo se declara (D-120)").anySatisfy(paso -> assertThat(paso)
                .containsEntry("assumption", "NON_NULL_DISCRIMINATOR").containsEntry("discriminator", "medio"));
        assertThat(respuesta.lista("signals")).as("el switch de cotizar sigue como deuda, pero no bloquea")
                .anySatisfy(senal -> assertThat(String.valueOf(senal.get("required")))
                        .contains("replaceConditionalWithPolymorphism"));

        assertThat(reemplazar(Map.of("class", "Cajero", "method", "cotizar", "discriminator", "medio")).exito()).isTrue();
        Respuesta cierre = Respuesta.de(new ValidateSession(Profile.DOMAIN.rulesWith(RuleSettings.defaults()))
                .execute(workspace, new OperationRequest(Map.of())));
        assertThat(cierre.campos()).as(cierre.campos().toString()).containsEntry("status", "ok");
    }

    @Test
    void unSwitchPorPatronConDefaultTambien() throws IOException {
        dominio("medios-con-condicional");

        Respuesta respuesta = reemplazar(Map.of("class", "Cajero", "method", "cotizar", "discriminator", "medio"));

        assertThat(respuesta.exito()).as(respuesta.campos().toString()).isTrue();
        assertThat(fuente("Cajero")).contains("return medio.cotizar(carrito, envio);").doesNotContain("switch");
        assertThat(fuente("Tarjeta")).contains("return this.conRecargo(carrito.total());");
        assertThat(fuente("ValeDeRegalo")).contains("return carrito.total().sumar(envio);");
        assertThat(fuente("Efectivo")).contains("return carrito.total();");
    }

    @Test
    void elDiscriminadorTieneQueSerUnParametroOUnCampo() {
        dominio("medios-con-condicional");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "pago"));

        assertThat(subcodigos(respuesta)).containsExactly("DISCRIMINATOR_NOT_FOUND");
    }

    @Test
    void elMetodoTieneQueExistir() {
        dominio("medios-con-condicional");

        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Cajero", "method", "pagar", "discriminator", "medio"))))
                .containsExactly("METHOD_NOT_FOUND");
    }

    @Test
    void unDiscriminadorQueNoEsUnRolNoEntra() {
        dominio("medios-con-condicional");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator",
                "carrito"));

        assertThat(subcodigos(respuesta)).containsExactly("DISCRIMINATOR_NOT_A_ROLE");
        assertThat(respuesta.lista("violations").getFirst().get("required").toString()).contains("defineRole",
                "addImplementor");
    }

    @Test
    void elRolPedidoTieneQueSerElTipoDelDiscriminadorYCrearUnoNuevoNoEstaDisponible() {
        dominio("medios-con-condicional");

        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio",
                "roleName", "Carrito")))).containsExactly("ROLE_MISMATCH");
        assertThat(subcodigos(rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio",
                "roleName", "FormaDePago")))).containsExactly("ROLE_NOT_FOUND");
    }

    @Test
    void elMensajeNuevoNoPuedeSobrecargarUnoDelRol() {
        dominio("medios-con-condicional");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio",
                "selector", "admite"));

        assertThat(subcodigos(respuesta)).containsExactly("SELECTOR_COLLISION");
    }

    @Test
    void unCodigoDeTipoPideReplaceTypeCodeWithState() {
        dominio("envios-codigo-de-tipo");

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Envio", "method", "estaEn", "discriminator",
                "consultado"));

        assertThat(subcodigos(respuesta)).containsExactly("DISCRIMINATOR_IS_A_TYPE_CODE");
        assertThat(respuesta.lista("violations").getFirst().get("required").toString())
                .contains("replaceTypeCodeWithState");
    }

    @Test
    void soloSeToleraLaDeudaDePreguntasPorTipoNoOtraDeLasClasesTocadas() {
        dominio("medios-con-condicional");
        new Dominios(raiz).conFuente("Efectivo.java", """
                package com.empresa.proyecto.domain;

                public final class Efectivo implements MedioDePago {

                    @Override
                    public boolean admite(Dinero importe) {
                        return true;
                    }
                }
                """);

        Respuesta respuesta = rechazoSinEscribir(Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio"));

        assertThat(respuesta.campos()).containsEntry("rule", "NAMING").containsEntry("preexisting", true);
    }
}
