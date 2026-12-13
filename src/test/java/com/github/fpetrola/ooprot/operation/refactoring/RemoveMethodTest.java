package com.github.fpetrola.ooprot.operation.refactoring;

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

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Escritor;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.behavior.DefineMessage;
import com.github.fpetrola.ooprot.operation.polymorphism.AddImplementor;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * {@code removeMethod} (Fase 9): borra un método que nadie envía y que no implementa un mensaje de rol ni de un
 * supertipo. Con emisores (en el dominio o fuera de él), {@code PRECONDITION_FAILED} con {@code evidence.items}; un
 * selector sobrecargado sin {@code arity}, {@code INVALID_INPUT}.
 */
class RemoveMethodTest {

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

    private Respuesta borrar(String clase, String selector) {
        return escritor.ejecutar(new RemoveMethod(), Map.of("class", clase, "selector", selector));
    }

    private Respuesta borrar(String clase, String selector, int aridad) {
        return escritor.ejecutar(new RemoveMethod(), Map.of("class", clase, "selector", selector, "arity", aridad));
    }

    private Respuesta mensaje(String clase, String selector, List<Object> params, String retorno, String cuerpo) {
        return escritor.ejecutar(new DefineMessage(), Map.of("class", clase, "selector", selector, "params", params,
                "returnType", retorno, "body", cuerpo, "visibility", "public"));
    }

    private static Object subcodigo(Respuesta respuesta) {
        return respuesta.lista("violations").getFirst().get("subcode");
    }

    @SuppressWarnings("unchecked")
    private static List<String> items(Respuesta respuesta) {
        return (List<String>) respuesta.lista("evidence").getFirst().get("items");
    }

    @Test
    void borraUnMetodoSinEmisoresYBajaElWmc() {
        Respuesta respuesta = borrar("Carrito", "contiene");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("status", "applied")
                .containsEntry("files", List.of("src/main/java/com/empresa/proyecto/domain/Carrito.java"));
        assertThat(escritor.fuente("Carrito")).doesNotContain("contiene").contains("public Dinero total()");
        Map<String, Object> metricas = respuesta.mapa("metrics");
        int antes = wmc(metricas, "before");
        int despues = wmc(metricas, "after");
        assertThat(despues).isLessThan(antes);
    }

    @SuppressWarnings("unchecked")
    private static int wmc(Map<String, Object> metricas, String momento) {
        Map<String, Object> clases = (Map<String, Object>) metricas.get(momento);
        return ((Number) ((Map<String, Object>) clases.get("com.empresa.proyecto.domain.Carrito")).get("wmc")).intValue();
    }

    @Test
    void unMetodoConEmisoresEnOtraClaseNoSeBorra() {
        ArbolDeArchivos antes = escritor.fuentes();

        Respuesta respuesta = borrar("ValeDeRegalo", "saldoTrasPagar");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("HAS_SENDERS");
        assertThat(items(respuesta)).singleElement().asString().startsWith("Cliente:");
        assertThat(escritor.fuentes()).isEqualTo(antes);
    }

    @Test
    void unMetodoQueLaPropiaClaseSeEnviaTieneEmisores() {
        mensaje("Carrito", "totalDoble", List.of(), "Dinero", "return total().sumar(total());");

        Respuesta respuesta = borrar("Carrito", "total");

        assertThat(subcodigo(respuesta)).isEqualTo("HAS_SENDERS");
        assertThat(items(respuesta)).allSatisfy(item -> assertThat(item).startsWith("Carrito:"));
    }

    @Test
    void unaReferenciaAlMetodoTambienEsUnEmisor() {
        Respuesta referencia = mensaje("Carrito", "repetidosEn", List.of(Map.of("name", "otros", "type", "List<Dinero>")),
                "long", "return otros.stream().filter(this::contiene).count();");

        Respuesta respuesta = borrar("Carrito", "contiene");

        assertThat(referencia.campos()).as(referencia.campos().toString()).containsEntry("status", "applied");
        assertThat(subcodigo(respuesta)).isEqualTo("HAS_SENDERS");
    }

    @Test
    void unEmisorFueraDelDominioTambienCuenta() throws IOException {
        Path test = raiz.resolve("src/test/java/com/empresa/proyecto/CarritoTest.java");
        Files.createDirectories(test.getParent());
        Files.writeString(test, """
                package com.empresa.proyecto;

                class CarritoTest {
                    boolean prueba(com.empresa.proyecto.domain.Carrito carrito, com.empresa.proyecto.domain.Dinero precio) {
                        return carrito.contiene(precio);
                    }
                }
                """);

        Respuesta respuesta = borrar("Carrito", "contiene");

        assertThat(subcodigo(respuesta)).isEqualTo("HAS_SENDERS");
        assertThat(items(respuesta)).containsExactly("src/test/java/com/empresa/proyecto/CarritoTest.java:5");
    }

    /**
     * Revisión de la Fase 9a: un emisor de fuera del dominio que no nombra la clase (la recibe de una fábrica,
     * {@code fabrica.crear().contiene(precio)}) también cuenta. Fuera del dominio no se resuelven tipos: basta el
     * selector (falla cerrado, D-101).
     */
    @Test
    void unEmisorFueraDelDominioQueNoNombraLaClaseTambienCuenta() throws IOException {
        Path app = raiz.resolve("src/main/java/com/empresa/proyecto/app/App.java");
        Files.createDirectories(app.getParent());
        Files.writeString(app, """
                package com.empresa.proyecto.app;

                class App {
                    boolean usar(Fabrica fabrica, Object precio) {
                        return fabrica.crear().contiene(precio);
                    }
                }
                """);

        Respuesta respuesta = borrar("Carrito", "contiene");

        assertThat(subcodigo(respuesta)).isEqualTo("HAS_SENDERS");
        assertThat(items(respuesta)).containsExactly("src/main/java/com/empresa/proyecto/app/App.java:5");
    }

    @Test
    void unSelectorSobrecargadoSinAridadEsEntradaInvalidaYConAridadSeBorra() {
        mensaje("Carrito", "contiene", List.of(Map.of("name", "uno", "type", "Dinero"), Map.of("name", "otro", "type", "Dinero")),
                "boolean", "return precios.contains(uno) && precios.contains(otro);");

        Respuesta ambiguo = borrar("Carrito", "contiene");
        Respuesta conAridad = borrar("Carrito", "contiene", 2);

        assertThat(ambiguo.campos()).as(ambiguo.campos().toString()).containsEntry("rule", "INVALID_INPUT");
        assertThat(subcodigo(ambiguo)).isEqualTo("OVERLOADED_SELECTOR");
        assertThat(conAridad.campos()).as(conAridad.campos().toString()).containsEntry("status", "applied");
        assertThat(escritor.fuente("Carrito")).contains("public boolean contiene(Dinero precio)").doesNotContain("otro");
    }

    @Test
    void unMetodoQueImplementaUnMensajeDeRolNoSeBorra() {
        escritor.ejecutar(new AddImplementor(), Map.of("role", "MedioDePago", "class", "Tarjeta"));

        Respuesta respuesta = borrar("Tarjeta", "admite");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("IMPLEMENTS_ROLE_MESSAGE");
    }

    @Test
    void unMetodoDeUnSupertipoNoSeBorra() {
        Respuesta respuesta = borrar("Dinero", "equals");

        assertThat(respuesta.campos()).as(respuesta.campos().toString()).containsEntry("rule", "PRECONDITION_FAILED");
        assertThat(subcodigo(respuesta)).isEqualTo("OVERRIDES_SUPERTYPE");
    }

    @Test
    void unMetodoOUnaClaseQueNoExistenOUnRol() {
        assertThat(subcodigo(borrar("Carrito", "vaciar"))).isEqualTo("METHOD_NOT_FOUND");
        assertThat(subcodigo(borrar("Carrito", "contiene", 3))).isEqualTo("METHOD_NOT_FOUND");
        assertThat(subcodigo(borrar("Cheque", "pagar"))).isEqualTo("CLASS_NOT_FOUND");
        assertThat(subcodigo(borrar("MedioDePago", "admite"))).isEqualTo("NOT_A_CLASS");
    }

    @Test
    void unaAridadNegativaEsEntradaInvalida() {
        Respuesta respuesta = escritor.ejecutar(new RemoveMethod(), Map.of("class", "Carrito", "selector", "contiene",
                "arity", -1));

        assertThat(respuesta.campos()).containsEntry("rule", "INVALID_INPUT");
    }
}
