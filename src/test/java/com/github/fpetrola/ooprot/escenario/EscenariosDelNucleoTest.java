package com.github.fpetrola.ooprot.escenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;

/** Los escenarios de {@code escenarios/nucleo}: el pipeline de la Fase 1 con la operación de prueba. */
class EscenariosDelNucleoTest {

    private final ScenarioRunner runner = new ScenarioRunner(new OperationCatalog(List.of(new DescribeModel(),
            new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(new InMemoryCompiler())))));

    @TestFactory
    Stream<DynamicTest> escenariosDelNucleo() throws URISyntaxException {
        Path grupo = Path.of(EscenariosDelNucleoTest.class.getResource("/escenarios/nucleo").toURI());
        List<Escenario> escenarios = Escenario.delGrupo(grupo);
        assertThat(escenarios).isNotEmpty();
        return escenarios.stream().map(escenario -> DynamicTest.dynamicTest(escenario.nombre(), () -> {
            Path proyecto = Files.createTempDirectory("escenario-");
            try {
                assertThat(runner.ejecutar(escenario, proyecto)).isEmpty();
            } finally {
                borrar(proyecto);
            }
        }));
    }

    private static void borrar(Path directorio) {
        try (Stream<Path> rutas = Files.walk(directorio)) {
            for (Path ruta : rutas.sorted((a, b) -> b.compareTo(a)).toList()) {
                Files.deleteIfExists(ruta);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
