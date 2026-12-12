package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AppliedTest {

    @Test
    void seRepresentaComoExitoConArchivosMetricasYTiempos() {
        RespuestaCapturada escritor = new RespuestaCapturada();
        Timings tiempos = Timings.none().with("commit", Duration.ofMillis(4));

        Map<String, Object> respuesta = new Applied(new OperationId("defineConcept"),
                List.of("src/main/java/com/empresa/proyecto/domain/Catalogo.java"), tiempos).renderOn(escritor);

        assertThat(escritor.fueExito()).isTrue();
        assertThat(respuesta).containsExactly(
                Map.entry("op", "defineConcept"),
                Map.entry("status", "applied"),
                Map.entry("files", List.of("src/main/java/com/empresa/proyecto/domain/Catalogo.java")),
                Map.entry("metrics", Map.of("before", Map.of(), "after", Map.of())),
                Map.entry("timings", Map.of("commit", 4L)));
    }

    @Test
    void llevaLasMetricasAntesYDespuesDeCadaClaseTocada() {
        Map<String, Map<String, Object>> antes = Map.of("com.empresa.proyecto.domain.Carrito",
                Map.of("tcc", 1.0, "woc", 1.0, "wmc", 5, "atfd", 0));
        Map<String, Map<String, Object>> despues = Map.of("com.empresa.proyecto.domain.Carrito",
                Map.of("tcc", 0.5, "woc", 1.0, "wmc", 6, "atfd", 1));

        Map<String, Object> respuesta = new Applied(new OperationId("defineMessage"),
                List.of("src/main/java/com/empresa/proyecto/domain/Carrito.java"), antes, despues, Timings.none())
                .renderOn(new RespuestaCapturada());

        assertThat(respuesta).containsEntry("metrics", Map.of("before", antes, "after", despues));
    }
}
