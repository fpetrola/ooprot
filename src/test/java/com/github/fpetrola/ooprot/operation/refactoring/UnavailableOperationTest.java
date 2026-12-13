package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.github.fpetrola.ooprot.fixture.ArbolDeArchivos;
import com.github.fpetrola.ooprot.fixture.Dominios;
import com.github.fpetrola.ooprot.fixture.Respuesta;
import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Las cinco operaciones de refactoring declaradas pero no disponibles en esta etapa (Fase 5, mcp2.md): publican su
 * esquema real, validan su entrada igual que cualquier escritura y responden {@code NOT_AVAILABLE_IN_PHASE} con la
 * forma de lograr el efecto con las operaciones disponibles. No escriben código; el intento queda en la bitácora.
 */
class UnavailableOperationTest {

    private static final String REQUIRED = "Usar una operación disponible; no existe una vía alternativa de escritura.";

    @TempDir
    Path raiz;

    private Workspace workspace;

    @BeforeEach
    void abrir() {
        new Dominios(raiz).con("tuslibros");
        workspace = Workspace.at(raiz);
    }

    @AfterEach
    void cerrar() {
        workspace.close();
    }

    /** Cada operación con la solicitud de ejemplo de mcp2.md y sus argumentos obligatorios. */
    static Stream<Arguments> operaciones() {
        return Stream.of(
                Arguments.of(new MoveMethod(), "moveMethod",
                        Map.of("sourceClass", "Cajero", "method", "total", "targetClass", "Carrito"),
                        List.of("sourceClass", "method", "targetClass")),
                Arguments.of(new ExtractClass(), "extractClass",
                        Map.of("sourceClass", "Carrito", "newName", "Renglones", "fields", List.of("cantidades"),
                                "methods", List.of("agregar"),
                                "responsibility", "Conoce cuántas unidades de cada libro hay en el carrito."),
                        List.of("sourceClass", "newName", "fields", "methods", "responsibility")),
                Arguments.of(new ReplaceConditionalWithPolymorphism(), "replaceConditionalWithPolymorphism",
                        Map.of("class", "Cajero", "method", "cobrar", "discriminator", "medio", "roleName", "MedioDePago"),
                        List.of("class", "method", "discriminator")),
                Arguments.of(new ReplacePrimitiveWithObject(), "replacePrimitiveWithObject",
                        Map.of("class", "Cantidad", "field", "unidades", "valueObjectName", "Unidades",
                                "operatorMapping", Map.of("+", "sumar")),
                        List.of("class", "field", "valueObjectName")),
                Arguments.of(new ReplaceTypeCodeWithState(), "replaceTypeCodeWithState",
                        Map.of("class", "SesionDeCarrito", "field", "estado", "stateRoleName", "EstadoDeSesion"),
                        List.of("class", "field", "stateRoleName")));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("operaciones")
    void respondeNotAvailableInPhaseConElRequiredDelEjemploYSinEscribir(Operation operacion, String nombre,
            Map<String, Object> ejemplo, List<String> obligatorios) {
        ArbolDeArchivos antes = ArbolDeArchivos.de(raiz.resolve("src"));

        Respuesta respuesta = Respuesta.de(operacion.execute(workspace, new OperationRequest(ejemplo)));

        assertThat(respuesta.exito()).isFalse();
        assertThat(respuesta.campos()).containsEntry("op", nombre).containsEntry("status", "rejected")
                .containsEntry("rule", "NOT_AVAILABLE_IN_PHASE")
                .containsEntry("reason", "La operación " + nombre + " todavía no está disponible.")
                .containsEntry("required", REQUIRED);
        assertThat(respuesta.lista("evidence").getFirst()).containsEntry("operation", nombre).containsKey("alternative");
        assertThat(String.valueOf(respuesta.lista("evidence").getFirst().get("alternative"))).isNotBlank();
        assertThat(ArbolDeArchivos.de(raiz.resolve("src"))).isEqualTo(antes);
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("operaciones")
    void faltaCualquierArgumentoObligatorioEsEntradaInvalida(Operation operacion, String nombre,
            Map<String, Object> ejemplo, List<String> obligatorios) {
        for (String obligatorio : obligatorios) {
            Map<String, Object> incompleto = new HashMap<>(ejemplo);
            incompleto.remove(obligatorio);

            Respuesta respuesta = Respuesta.de(operacion.execute(workspace, new OperationRequest(incompleto)));

            assertThat(respuesta.campos()).as(nombre + " sin " + obligatorio).containsEntry("rule", "INVALID_INPUT");
            assertThat(String.valueOf(respuesta.lista("evidence"))).contains(obligatorio);
        }
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("operaciones")
    void elEsquemaPublicaLosArgumentosRealesYSusObligatorios(Operation operacion, String nombre,
            Map<String, Object> ejemplo, List<String> obligatorios) {
        Map<String, Object> esquema = operacion.describeOn((name, description, parameters) -> parameters.jsonSchema());

        assertThat(esquema.get("required")).isEqualTo(obligatorios);
        assertThat(new java.util.HashSet<Object>(((Map<?, ?>) esquema.get("properties")).keySet()))
                .isEqualTo(new java.util.HashSet<Object>(ejemplo.keySet()));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("operaciones")
    void unArgumentoNoDeclaradoEsEntradaInvalida(Operation operacion, String nombre, Map<String, Object> ejemplo,
            List<String> obligatorios) {
        Map<String, Object> deMas = new HashMap<>(ejemplo);
        deMas.put("forzar", true);

        assertThat(Respuesta.de(operacion.execute(workspace, new OperationRequest(deMas))).campos())
                .containsEntry("rule", "INVALID_INPUT");
    }

    /** Los nombres de clase se validan como en cualquier operación (D-024): simples, sin paquete ni inyección. */
    @Test
    void unNombreDeClaseInvalidoEsEntradaInvalida() {
        Respuesta calificado = Respuesta.de(new MoveMethod().execute(workspace, new OperationRequest(Map.of(
                "sourceClass", "com.empresa.Cajero", "method", "total", "targetClass", "Carrito"))));
        Respuesta selectorInvalido = Respuesta.de(new MoveMethod().execute(workspace, new OperationRequest(Map.of(
                "sourceClass", "Cajero", "method", "total(); }", "targetClass", "Carrito"))));
        Respuesta campoInvalido = Respuesta.de(new ReplaceTypeCodeWithState().execute(workspace, new OperationRequest(Map.of(
                "class", "SesionDeCarrito", "field", "estado actual", "stateRoleName", "EstadoDeSesion"))));

        assertThat(calificado.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(selectorInvalido.campos()).containsEntry("rule", "INVALID_INPUT");
        assertThat(campoInvalido.campos()).containsEntry("rule", "INVALID_INPUT");
    }

    @Test
    void elSelectorPuedeLlevarLaAridad() {
        Respuesta respuesta = Respuesta.de(new MoveMethod().execute(workspace, new OperationRequest(Map.of(
                "sourceClass", "Cajero", "method", "total/0", "targetClass", "Carrito"))));

        assertThat(respuesta.campos()).containsEntry("rule", "NOT_AVAILABLE_IN_PHASE");
    }

    @Test
    void elIntentoQuedaEnLaBitacora() throws IOException {
        new MoveMethod().execute(workspace, new OperationRequest(Map.of("sourceClass", "Cajero", "method", "total",
                "targetClass", "Carrito")));

        List<String> lineas = Files.readAllLines(raiz.resolve(".oop-protocol/audit.jsonl"));
        assertThat(lineas.getLast()).contains("\"op\":\"moveMethod\"").contains("\"rule\":\"NOT_AVAILABLE_IN_PHASE\"");
    }
}
