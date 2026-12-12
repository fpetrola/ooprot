package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;

class DescribeModelTest {

    private final DescribeModel operacion = new DescribeModel();

    @Test
    void respondeASuNombreYANingunOtro() {
        assertThat(operacion.answersTo("describeModel")).isTrue();
        assertThat(operacion.answersTo("readSource")).isFalse();
    }

    @Test
    void publicaElFiltroOpcionalPorPaquete() {
        Map<String, Object> esquema = operacion.describeOn((nombre, descripcion, parametros) -> parametros.jsonSchema());

        assertThat(esquema.get("properties")).asInstanceOf(MAP).containsKey("package");
        assertThat(esquema.get("required")).isEqualTo(List.of());
    }

    @Test
    void enEstaFaseRespondeOkSinClases() {
        Map<String, Object> respuesta = operacion.execute(new OperationRequest(Map.of())).renderOn(new ResponseWriter<>() {
            @Override
            public Map<String, Object> success(Map<String, Object> response) {
                return response;
            }

            @Override
            public Map<String, Object> failure(Map<String, Object> response) {
                throw new AssertionError("no se esperaba un fallo: " + response);
            }
        });

        assertThat(respuesta).isEqualTo(Map.of("op", "describeModel", "status", "ok", "classes", List.of()));
    }
}
