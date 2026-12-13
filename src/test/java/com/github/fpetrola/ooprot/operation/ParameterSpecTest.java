package com.github.fpetrola.ooprot.operation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.outcome.RejectedException;

class ParameterSpecTest {

    @Test
    void sinParametrosDescribeUnObjetoVacioQueNoAdmiteCamposExtra() {
        assertThat(ParameterSpec.none().jsonSchema()).isEqualTo(Map.of(
                "type", "object",
                "properties", Map.of(),
                "required", List.of(),
                "additionalProperties", false));
    }

    @Test
    void unTextoOpcionalApareceEnPropiedadesPeroNoEnRequeridos() {
        Map<String, Object> esquema = ParameterSpec.none()
                .withOptionalText("package", "Limita la lista a un paquete del dominio.")
                .jsonSchema();

        assertThat(esquema.get("properties")).isEqualTo(Map.of(
                "package", Map.of("type", "string", "description", "Limita la lista a un paquete del dominio.")));
        assertThat(esquema.get("required")).isEqualTo(List.of());
    }

    @Test
    void unTextoObligatorioApareceEnRequeridos() {
        Map<String, Object> esquema = ParameterSpec.none()
                .withRequiredText("class", "Nombre de la clase.")
                .jsonSchema();

        assertThat(esquema.get("required")).isEqualTo(List.of("class"));
    }

    @Test
    void agregarUnParametroNoModificaLaEspecificacionOriginal() {
        ParameterSpec original = ParameterSpec.none();
        original.withRequiredText("class", "Nombre de la clase.");

        assertThat(original.jsonSchema().get("properties")).isEqualTo(Map.of());
    }

    @Test
    @SuppressWarnings("unchecked")
    void elEsquemaYSusPartesSonInmutables() {
        Map<String, Object> esquema = ParameterSpec.none().withRequiredText("class", "Nombre de la clase.").jsonSchema();
        Map<String, Object> propiedades = (Map<String, Object>) esquema.get("properties");
        Map<String, Object> propiedad = (Map<String, Object>) propiedades.get("class");
        List<String> requeridos = (List<String>) esquema.get("required");

        assertThatThrownBy(() -> esquema.put("type", "array")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> propiedades.clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> propiedad.put("type", "integer")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> requeridos.add("otro")).isInstanceOf(UnsupportedOperationException.class);
    }

    private final ParameterSpec claseYCuerpo = ParameterSpec.none()
            .withRequiredText("name", "Nombre de la clase.")
            .withOptionalText("body", "Sentencias.");

    @Test
    void validaUnPedidoConLosArgumentosDeclarados() {
        claseYCuerpo.validate(new OperationRequest(Map.of("name", "Carrito", "body", "return;")));
        claseYCuerpo.validate(new OperationRequest(Map.of("name", "Carrito")));
    }

    @Test
    void unOpcionalNuloCuentaComoAusente() {
        Map<String, Object> argumentos = new HashMap<>();
        argumentos.put("name", "Carrito");
        argumentos.put("body", null);

        claseYCuerpo.validate(new OperationRequest(argumentos));
    }

    @Test
    void rechazaUnObligatorioAusente() {
        assertThatThrownBy(() -> claseYCuerpo.validate(new OperationRequest(Map.of("body", "return;"))))
                .isInstanceOf(RejectedException.class)
                .hasMessageContaining("INVALID_INPUT").hasMessageContaining("name");
    }

    @Test
    void rechazaUnArgumentoDeOtroTipo() {
        assertThatThrownBy(() -> claseYCuerpo.validate(new OperationRequest(Map.of("name", 42))))
                .isInstanceOf(RejectedException.class)
                .hasMessageContaining("INVALID_INPUT").hasMessageContaining("name");
    }

    @Test
    void rechazaUnArgumentoNoDeclarado() {
        assertThatThrownBy(() -> claseYCuerpo.validate(new OperationRequest(Map.of("name", "Carrito", "extra", "x"))))
                .isInstanceOf(RejectedException.class)
                .hasMessageContaining("INVALID_INPUT").hasMessageContaining("extra");
    }

    // --- Fase 4: argumentos estructurados (listas, objetos, banderas, mapas) ---

    private final ParameterSpec concepto = ParameterSpec.none()
            .withRequiredText("name", "Nombre.")
            .withRequiredObjectList("collaborators", "Colaboradores.", ParameterSpec.none()
                    .withRequiredText("name", "Campo.")
                    .withRequiredText("type", "Tipo.")
                    .withOptionalFlag("internal", "Estado propio."))
            .withOptionalTextList("invariants", "Invariantes.")
            .withOptionalTextMap("constructorArgs", "Argumento por dueño.")
            .withOptionalTextOrObjectList("params", "Parámetros.", ParameterSpec.none()
                    .withRequiredText("name", "Nombre.")
                    .withRequiredText("type", "Tipo."));

    @Test
    @SuppressWarnings("unchecked")
    void describeListasDeObjetosBanderasListasDeTextosYMapasComoJsonSchema() {
        Map<String, Object> propiedades = (Map<String, Object>) concepto.jsonSchema().get("properties");

        Map<String, Object> colaboradores = (Map<String, Object>) propiedades.get("collaborators");
        assertThat(colaboradores).containsEntry("type", "array");
        Map<String, Object> item = (Map<String, Object>) colaboradores.get("items");
        assertThat(item).containsEntry("type", "object").containsEntry("required", List.of("name", "type"))
                .containsEntry("additionalProperties", false);
        assertThat((Map<String, Object>) ((Map<String, Object>) item.get("properties")).get("internal"))
                .containsEntry("type", "boolean");
        assertThat((Map<String, Object>) propiedades.get("invariants")).containsEntry("type", "array")
                .containsEntry("items", Map.of("type", "string"));
        assertThat((Map<String, Object>) propiedades.get("constructorArgs")).containsEntry("type", "object")
                .containsEntry("additionalProperties", Map.of("type", "string"));
        assertThat((Map<String, Object>) ((Map<String, Object>) propiedades.get("params")).get("items"))
                .containsKey("anyOf");
        assertThat(concepto.jsonSchema().get("required")).isEqualTo(List.of("name", "collaborators"));
    }

    @Test
    void validaUnPedidoEstructuradoBienFormado() {
        concepto.validate(new OperationRequest(Map.of("name", "Carrito",
                "collaborators", List.of(Map.of("name", "precios", "type", "Map<Libro, Dinero>", "internal", true)),
                "invariants", List.of("monto.signum() >= 0"),
                "constructorArgs", Map.of("Libreria", "cajero"),
                "params", List.of("Libro", Map.of("name", "precio", "type", "Dinero")))));
    }

    @Test
    void rechazaCadaProblemaDeUnElementoAnidadoNombrandoSuRuta() {
        assertThat(violaciones(() -> concepto.validate(new OperationRequest(Map.of("name", "Carrito",
                "collaborators", List.of(Map.of("name", "precios"), Map.of("name", 3, "type", "Dinero", "extra", "x")))))))
                .contains("collaborators[0].type")
                .contains("collaborators[1].name")
                .contains("collaborators[1].extra");
    }

    @Test
    void rechazaUnaListaQueNoEsListaUnaBanderaQueNoEsBooleanaYUnMapaConValoresQueNoSonTexto() {
        assertThat(violaciones(() -> concepto.validate(new OperationRequest(Map.of("name", "Carrito",
                "collaborators", "precios",
                "invariants", List.of(1),
                "constructorArgs", Map.of("Libreria", 2))))))
                .contains("'collaborators'")
                .contains("invariants[0]")
                .contains("constructorArgs.Libreria");
        assertThatThrownBy(() -> concepto.validate(new OperationRequest(Map.of("name", "Carrito",
                "collaborators", List.of(Map.of("name", "p", "type", "T", "internal", "si"))))))
                .isInstanceOf(RejectedException.class)
                .hasMessageContaining("collaborators[0].internal");
    }

    @Test
    void unParametroEsUnTextoOUnObjetoConSusCampos() {
        assertThat(violaciones(() -> concepto.validate(new OperationRequest(Map.of("name", "Carrito",
                "collaborators", List.of(), "params", List.of(7, Map.of("name", "x")))))))
                .contains("params[0]")
                .contains("params[1].type");
    }

    /** El texto de todas las violaciones del rechazo (la excepción solo nombra la primera). */
    /** Fase 9: {@code arity} de {@code removeMethod}, un entero mayor o igual que cero. */
    @Test
    void unEnteroOpcionalAceptaCeroYPositivosYRechazaElResto() {
        ParameterSpec aridad = ParameterSpec.none().withOptionalCount("arity", "Aridad.");

        aridad.validate(new OperationRequest(Map.of("arity", 0)));
        aridad.validate(new OperationRequest(Map.of("arity", 3)));
        aridad.validate(new OperationRequest(Map.of()));
        assertThat(aridad.jsonSchema().get("properties").toString()).contains("type=integer", "minimum=0");
        for (Object invalido : java.util.List.<Object>of(-1, 2.5, "2", true)) {
            assertThatThrownBy(() -> aridad.validate(new OperationRequest(Map.of("arity", invalido))))
                    .as(String.valueOf(invalido)).isInstanceOf(RejectedException.class).hasMessageContaining("arity");
        }
        assertThat(new OperationRequest(Map.of("arity", 2)).count("arity")).hasValue(2);
        assertThat(new OperationRequest(Map.of()).count("arity")).isEmpty();
    }

    private static String violaciones(Runnable validacion) {
        try {
            validacion.run();
        } catch (RejectedException e) {
            return com.github.fpetrola.ooprot.fixture.Respuesta.de(e.outcomeFor(
                    new com.github.fpetrola.ooprot.outcome.OperationId("probar"))).campos().get("violations").toString();
        }
        throw new AssertionError("No rechazó");
    }
}
