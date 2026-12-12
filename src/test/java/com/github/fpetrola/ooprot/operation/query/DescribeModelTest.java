package com.github.fpetrola.ooprot.operation.query;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

import java.util.List;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.workspace.Workspace;

class DescribeModelTest {

    private final DescribeModel operacion = new DescribeModel();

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
    void enEstaFaseRespondeOkSinClases(@TempDir Path raiz) {
        Map<String, Object> respuesta = operacion.execute(Workspace.at(raiz), new OperationRequest(Map.of())).renderOn(new ResponseWriter<>() {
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
