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
}
