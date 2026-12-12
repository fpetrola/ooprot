package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class OkTest {

    private final ResponseWriter<String> escritor = new ResponseWriter<>() {
        @Override
        public String success(Map<String, Object> response) {
            return "exito " + response;
        }

        @Override
        public String failure(Map<String, Object> response) {
            return "fallo " + response;
        }
    };

    @Test
    void seRepresentaComoExitoConOperacionEstadoYCamposPropiosEnEseOrden() {
        String representacion = new Ok(new OperationId("describeModel"), Map.of("classes", List.of())).renderOn(escritor);

        assertThat(representacion).isEqualTo("exito {op=describeModel, status=ok, classes=[]}");
    }

    @Test
    void conservaElOrdenDeLosCamposPropios() {
        Map<String, Object> campos = new LinkedHashMap<>();
        campos.put("class", "com.empresa.proyecto.domain.Carrito");
        campos.put("source", "...");
        campos.put("zeta", 1);
        campos.put("alfa", 2);
        campos.put("medio", 3);

        String representacion = new Ok(new OperationId("readSource"), campos).renderOn(escritor);

        assertThat(representacion).isEqualTo(
                "exito {op=readSource, status=ok, class=com.empresa.proyecto.domain.Carrito, source=..., zeta=1, alfa=2, medio=3}");
    }

    @Test
    void aceptaCamposConValorNulo() {
        Map<String, Object> campos = new HashMap<>();
        campos.put("extends", null);

        String representacion = new Ok(new OperationId("describeModel"), campos).renderOn(escritor);

        assertThat(representacion).isEqualTo("exito {op=describeModel, status=ok, extends=null}");
    }
}
