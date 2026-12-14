package com.github.fpetrola.ooprot.operation.behavior;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashMap;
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
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code redefineMessage} (Versión 2, tramo 12a, D-156 a D-158): reemplaza el cuerpo de un método existente. El cuerpo
 * nuevo pasa por las mismas reglas que una escritura nueva; firma, modificadores y Javadoc no cambian; cada precondición
 * que falla deja {@code src/} igual.
 */
class RedefineMessageTest {

    @TempDir
    Path raiz;

    private Workspace workspace;
    private Escritor escritor;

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

    private Respuesta redefinir(String clase, String metodo, String cuerpo, String intencion, String razon) {
        Map<String, Object> argumentos = new HashMap<>(Map.of("class", clase, "method", metodo, "body", cuerpo,
                "intent", intencion));
        if (razon != null) {
            argumentos.put("reason", razon);
        }
        return escritor.ejecutar(new RedefineMessage(), argumentos);
    }

    private Respuesta rechazoSinEscribir(String clase, String metodo, String cuerpo, String intencion, String razon) {
        ArbolDeArchivos antes = escritor.fuentes();
        Respuesta respuesta = redefinir(clase, metodo, cuerpo, intencion, razon);
        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "rejected");
        assertThat(escritor.fuentes()).isEqualTo(antes);
        return respuesta;
    }

    private static List<Object> subcodigos(Respuesta respuesta) {
        return respuesta.lista("violations").stream().map(violacion -> violacion.get("subcode")).toList();
    }

    @Test
    void reemplazaElCuerpoSinTocarLaFirma() {
        Respuesta respuesta = redefinir("Tarjeta", "admite", "return limite.cubre(importe.sumar(Dinero.CERO));",
                "refactor", null);

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Tarjeta.java"));
        assertThat(escritor.fuente("Tarjeta")).contains("public boolean admite(Dinero importe) {")
                .contains("return limite.cubre(importe.sumar(Dinero.CERO));")
                .doesNotContain("return limite.cubre(importe);")
                .contains("Paga con el crédito que le da el banco.");
    }

    @Test
    void laRespuestaDiceLaIntencionYQueRefactorNoEsUnaPrueba() {
        Respuesta respuesta = redefinir("Tarjeta", "admite/1", "return limite.cubre(importe.sumar(Dinero.CERO));",
                "refactor", null);

        Map<String, Object> redefinicion = respuesta.mapa("redefinition");
        assertThat(redefinicion).containsEntry("class", "Tarjeta").containsEntry("method", "admite/1")
                .containsEntry("intent", "refactor");
        assertThat(redefinicion.get("notice").toString()).contains("el servidor no ejecuta el dominio")
                .contains("corré los tests del proyecto");
    }

    @Test
    void unMetodoQueNoExisteNoSeRedefine() {
        Respuesta respuesta = rechazoSinEscribir("Tarjeta", "cobra", "return true;", "refactor", null);

        assertThat(respuesta.campos()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigos(respuesta)).contains("METHOD_NOT_FOUND");
    }

    @Test
    void unaClaseQueNoExisteNoSeRedefine() {
        Respuesta respuesta = rechazoSinEscribir("Billetera", "admite", "return true;", "refactor", null);

        assertThat(subcodigos(respuesta)).contains("CLASS_NOT_FOUND");
    }

    @Test
    void unSelectorSobrecargadoPideLaAridad() {
        new Dominios(raiz).conFuente("Caja.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Guarda el dinero de las ventas del día.
                 */
                public final class Caja {

                    private final Dinero fondo;

                    public Caja(Dinero fondo) {
                        this.fondo = fondo;
                    }

                    public Dinero cerrar(Dinero ventas) {
                        return fondo.sumar(ventas);
                    }

                    public Dinero cerrar(Dinero ventas, Dinero propinas) {
                        return fondo.sumar(ventas).sumar(propinas);
                    }
                }
                """);

        Respuesta respuesta = rechazoSinEscribir("Caja", "cerrar", "return fondo;", "refactor", null);

        assertThat(subcodigos(respuesta)).contains("OVERLOADED_SELECTOR");
    }

    @Test
    void conLaAridadSeEligeUnaDeLasSobrecargas() {
        unSelectorSobrecargadoPideLaAridad();

        Respuesta respuesta = redefinir("Caja", "cerrar/2", "return fondo.sumar(propinas).sumar(ventas);", "refactor",
                null);

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Caja")).contains("return fondo.sumar(propinas).sumar(ventas);")
                .contains("return fondo.sumar(ventas);");
    }

    @Test
    void unMensajeDeRolSinCuerpoSeRedefineEnCadaImplementador() {
        Respuesta respuesta = rechazoSinEscribir("MedioDePago", "admite", "return true;", "refactor", null);

        assertThat(subcodigos(respuesta)).contains("ABSTRACT_MESSAGE");
    }

    @Test
    void elEqualsGeneradoDeUnValueObjectNoSeRedefine() {
        Respuesta respuesta = rechazoSinEscribir("Dinero", "equals", "return objeto == this;", "change",
                "identidad");

        assertThat(subcodigos(respuesta)).contains("GENERATED_MEMBER");
    }

    @Test
    void elMismoCuerpoNoEsUnaRedefinicion() {
        Respuesta respuesta = rechazoSinEscribir("Tarjeta", "admite", "return   limite.cubre( importe );", "refactor",
                null);

        assertThat(subcodigos(respuesta)).contains("SAME_BODY");
    }

    @Test
    void unCambioDeComportamientoPideLaRazon() {
        Respuesta respuesta = rechazoSinEscribir("Tarjeta", "admite", "return limite.cubre(importe.sumar(importe));",
                "change", null);

        assertThat(subcodigos(respuesta)).contains("MISSING_REASON");
    }

    @Test
    void unaIntencionDesconocidaEsInvalidInput() {
        Respuesta respuesta = rechazoSinEscribir("Tarjeta", "admite", "return true;", "mejora", null);

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void elCuerpoNuevoPasaPorLasReglasComoUnaEscrituraNueva() {
        Respuesta respuesta = rechazoSinEscribir("Cliente", "puedePagar",
                "if (medioPreferido instanceof ValeDeRegalo vale) { return vale.saldoTrasPagar(importe).cubre(importe); }"
                        + " return false;", "refactor", null);

        assertThat(respuesta.campos()).containsEntry("rule", "BODY_SUBSET").doesNotContainKey("preexisting");
        assertThat(subcodigos(respuesta)).contains("INSTANCEOF");
    }

    @Test
    void elCuerpoNuevoTieneQueCompilar() {
        Respuesta respuesta = rechazoSinEscribir("Tarjeta", "admite", "return limite.noExiste(importe);", "refactor",
                null);

        assertThat(respuesta.campos().toString()).containsAnyOf("COMPILE_FAILED", "UNRESOLVED_TYPE");
    }

    @Test
    void conIntentChangeSePuedeCambiarLaResponsabilidad() {
        Respuesta respuesta = escritor.ejecutar(new RedefineMessage(), Map.of("class", "Tarjeta", "method", "admite",
                "body", "return limite.cubre(importe.sumar(importe));", "intent", "change", "reason",
                "el banco retiene el doble", "responsibility", "Paga con el crédito que le da el banco, reteniendo el doble."));

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Tarjeta")).contains("reteniendo el doble");
    }

    @Test
    void conIntentRefactorLaResponsabilidadNoCambia() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = escritor.ejecutar(new RedefineMessage(), Map.of("class", "Tarjeta", "method", "admite",
                "body", "return limite.cubre(importe.sumar(Dinero.CERO));", "intent", "refactor", "responsibility",
                "Otra cosa."));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void sugiereQuitarLoQueQuedoSinEmisores() {
        new Dominios(raiz).conFuente("Caja.java", """
                package com.empresa.proyecto.domain;

                /**
                 * Guarda el dinero de las ventas del día.
                 */
                public final class Caja {

                    private final Dinero fondo;

                    public Caja(Dinero fondo) {
                        this.fondo = fondo;
                    }

                    public Dinero cerrar(Dinero ventas) {
                        return conFondo(ventas);
                    }

                    public Dinero conFondo(Dinero ventas) {
                        return fondo.sumar(ventas);
                    }

                    public Dinero conFondoYPropina(Dinero ventas) {
                        return fondo.sumar(ventas).sumar(ventas);
                    }
                }
                """);

        Respuesta respuesta = redefinir("Caja", "cerrar", "return conFondoYPropina(ventas);", "change",
                "las ventas llevan propina");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied");
        assertThat(respuesta.lista("next")).anySatisfy(sugerencia -> assertThat(sugerencia)
                .containsEntry("operation", "removeMethod").containsEntry("class", "Caja")
                .containsEntry("selector", "conFondo"));
        assertThat(respuesta.lista("next")).noneSatisfy(sugerencia -> assertThat(sugerencia)
                .containsEntry("selector", "conFondoYPropina"));
    }
}
