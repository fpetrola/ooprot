package com.github.fpetrola.ooprot.pipeline;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.outcome.OperationId;

class PipelinedOperationTest {

    private final PipelinedOperation<?> operacion =
            new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(new InMemoryCompiler()));

    @Test
    void respondeAlNombreDeLaOperacionDeEscritura() {
        assertThat(operacion.answersTo(CrearClaseDePrueba.NOMBRE)).isTrue();
        assertThat(operacion.answersTo(new OperationId("otra"))).isFalse();
    }

    @Test
    void publicaLaDescripcionYLosParametrosDeLaOperacionDeEscritura() {
        Object requeridos = operacion.describeOn((nombre, descripcion, parametros) -> parametros.jsonSchema().get("required"));

        assertThat(requeridos).asString().contains("name");
    }
}
