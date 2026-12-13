package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.workspace.Workspace;

class DescribeModelTest {

    private final DescribeModel operacion = new DescribeModel();

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void tusLibrosConUnSubpaquete() {
        new Dominios(raiz).con("tuslibros");
        new Dominios(raiz).conFuente("ventas/Factura.java", """
                package com.empresa.proyecto.domain.ventas;

                /** Documenta una venta. */
                public class Factura {
                }
                """);
        workspace = Workspace.at(raiz);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    @Test
    void respondeASuNombreYANingunOtro() {
        assertThat(operacion.answersTo(new OperationId("describeModel"))).isTrue();
        assertThat(operacion.answersTo(new OperationId("readSource"))).isFalse();
    }

    @Test
    void publicaElFiltroOpcionalPorPaquete() {
        Map<String, Object> esquema = operacion.describeOn((nombre, descripcion, parametros) -> parametros.jsonSchema());

        assertThat(esquema.get("properties")).asInstanceOf(MAP).containsKey("package");
        assertThat(esquema.get("required")).isEqualTo(List.of());
    }

    @Test
    void listaCadaClaseDelDominioConLosCamposDeMcp2() {
        Respuesta respuesta = describir(Map.of());

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.campos()).containsEntry("op", "describeModel").containsEntry("status", "ok");
        assertThat(respuesta.lista("classes")).extracting(clase -> clase.get("name"))
                .containsExactly("Cajero", "Carrito", "Catalogo", "Dinero", "Isbn", "Libro", "Factura");
        Map<String, Object> cajero = respuesta.lista("classes").getFirst();
        assertThat(cajero).containsKeys("class", "name", "package", "kind", "responsibility", "extends", "implements",
                "collaborators", "messages");
        assertThat(cajero).containsEntry("class", "com.empresa.proyecto.domain.Cajero").containsEntry("kind", "CLASS")
                .containsEntry("responsibility", "Cobra los carritos.")
                .containsEntry("collaborators", List.of(Map.of("name", "catalogo", "type", "Catalogo")))
                .containsEntry("messages", List.of(
                        Map.of("selector", "carritoNuevo", "arity", 0, "params", List.of(), "returns", "Carrito", "static", false),
                        Map.of("selector", "cobrar", "arity", 1, "params", List.of("Carrito"), "returns", "Dinero", "static", false)));
    }

    @Test
    void unRecordPublicaSusAccesoresImplicitosComoMensajesSinRepetirLosExplicitos(@TempDir Path otraRaiz) {
        try (Workspace conRecord = Workspace.at(new Dominios(otraRaiz).conFuente("Par.java", """
                package com.empresa.proyecto.domain;

                /** Dos enteros. */
                public record Par(int x, java.util.List<String> etiquetas) {
                    public int x() {
                        return x;
                    }

                    public int doble() {
                        return 2 * x;
                    }
                }
                """).con("tuslibros"))) {
            Respuesta respuesta = Respuesta.de(operacion.execute(conRecord, new OperationRequest(Map.of())));

            Map<String, Object> par = respuesta.lista("classes").stream()
                    .filter(clase -> "Par".equals(clase.get("name"))).findFirst().orElseThrow();
            assertThat(par).containsEntry("kind", "RECORD");
            assertThat(par.get("messages")).isEqualTo(List.of(
                    Map.of("selector", "etiquetas", "arity", 0, "params", List.of(), "returns", "java.util.List<String>",
                            "static", false),
                    Map.of("selector", "x", "arity", 0, "params", List.of(), "returns", "int", "static", false),
                    Map.of("selector", "doble", "arity", 0, "params", List.of(), "returns", "int", "static", false)));
        }
    }

    @Test
    void elFiltroPorPaqueteLimitaLaLista() {
        assertThat(describir(Map.of("package", "com.empresa.proyecto.domain.ventas")).lista("classes"))
                .extracting(clase -> clase.get("class")).containsExactly("com.empresa.proyecto.domain.ventas.Factura");
        assertThat(describir(Map.of("package", "com.empresa.proyecto.domain")).lista("classes")).hasSize(6);
        assertThat(describir(Map.of("package", "com.empresa.proyecto.domain.vacio")).lista("classes")).isEmpty();
    }

    @Test
    void unPaqueteFueraDelDominioEsEntradaInvalida() {
        Respuesta respuesta = describir(Map.of("package", "com.empresa.proyecto.app"));

        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).containsEntry("status", "rejected").containsEntry("rule", "INVALID_INPUT");
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("argument", "package");
    }

    @Test
    void argumentosMalFormadosSonEntradaInvalida() {
        assertThat(describir(Map.of("package", "com..domain")).campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(describir(Map.of("package", 7)).campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(describir(Map.of("paquete", "x")).campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void unWorkspaceSinDominioRespondeSinClases(@TempDir Path vacio) {
        try (Workspace sinDominio = Workspace.at(vacio)) {
            assertThat(Respuesta.de(operacion.execute(sinDominio, new OperationRequest(Map.of()))).campos())
                    .isEqualTo(Map.of("op", "describeModel", "status", "ok", "classes", List.of(),
                            "session", Map.of("open", false, "pending", 0)));
        }
    }

    @Test
    void noEscribeNadaNiSiquieraEnLaBitacoraAunqueRechace() {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz);

        describir(Map.of());
        describir(Map.of("package", "fuera.del.dominio"));

        assertThat(ArbolDeArchivos.de(raiz)).isEqualTo(antes);
    }

    /** E-088 (D-086): el modelo dice si hay clases tocadas que todavía no pasaron por validateSession. */
    @Test
    void informaElEstadoDeLaSesion() {
        Map<String, Object> sinTocar = describir(Map.of()).campos();
        workspace.journal().append(new com.github.fpetrola.ooprot.audit.JournalEntry(java.util.UUID.randomUUID(),
                java.time.Instant.now(), Map.of(), new com.github.fpetrola.ooprot.outcome.Applied(
                        new OperationId("defineMessage"), List.of(), Map.of(),
                        Map.of("com.empresa.proyecto.domain.Cajero", Map.of()), com.github.fpetrola.ooprot.outcome.Timings.none()),
                com.github.fpetrola.ooprot.outcome.Timings.none()));

        assertThat(sinTocar).containsEntry("session", Map.of("open", false, "pending", 0));
        assertThat(describir(Map.of()).campos()).containsEntry("session", Map.of("open", true, "pending", 1));
    }

    private Respuesta describir(Map<String, Object> argumentos) {
        return Respuesta.de(operacion.execute(workspace, new OperationRequest(argumentos)));
    }
}
