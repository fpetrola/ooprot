package com.github.fpetrola.ooprot.escenario;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.workspace.Workspace;

class ScenarioRunnerTest {

    private static final String LIBRO = "package com.empresa.proyecto.domain;\n\npublic class Libro {\n}\n";

    @TempDir
    Path escenario;

    @TempDir
    Path proyecto;

    private final ScenarioRunner runner = new ScenarioRunner(new OperationCatalog(List.of(
            new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(new InMemoryCompiler(), Profile.DOMAIN.rulesWith(RuleSettings.defaults()))),
            new ConsultaQueEscribe())));

    @BeforeEach
    void escenarioQueCreaUnaClase() throws IOException {
        Files.createDirectories(escenario.resolve("dominio"));
        Files.writeString(escenario.resolve("dominio/Libro.java"), LIBRO);
        Files.writeString(escenario.resolve("operaciones.jsonl"), "{\"op\": \"crearClaseDePrueba\", \"args\": {\"name\": \"Editorial\"}}\n");
        Files.writeString(escenario.resolve("esperado.jsonl"), "{\"status\": \"applied\"}\n");
    }

    @Test
    void sinEsperadoSoloSeComparanLosPasos() {
        assertThat(runner.ejecutar(new Escenario(escenario), proyecto)).isEmpty();
    }

    @Test
    void conEsperadoElEstadoFinalDeLosFuentesTieneQueCoincidir() throws IOException {
        Path esperado = Files.createDirectories(escenario.resolve("esperado"));
        Files.writeString(esperado.resolve("Libro.java"), LIBRO);
        Files.writeString(esperado.resolve("Editorial.java"), """
                package com.empresa.proyecto.domain;

                /**
                 * Clase de prueba.
                 */
                public class Editorial {

                    public void probar() {
                    }
                }
                """);

        assertThat(runner.ejecutar(new Escenario(escenario), proyecto)).isEmpty();
    }

    @Test
    void unArchivoDistintoOFaltanteEnElEstadoFinalEsUnaDiferencia() throws IOException {
        Path esperado = Files.createDirectories(escenario.resolve("esperado"));
        Files.writeString(esperado.resolve("Libro.java"), LIBRO.replace("Libro {", "Libro { int x;"));
        Files.writeString(esperado.resolve("Autor.java"), "class Autor {}");

        List<String> diferencias = runner.ejecutar(new Escenario(escenario), proyecto);

        assertThat(diferencias).singleElement().satisfies(diferencia -> assertThat(diferencia)
                .contains("estado final").contains("Libro.java").contains("Autor.java").contains("Editorial.java"));
    }

    @Test
    void unaConsultaQueAgregaUnaLineaALaBitacoraEsUnaDiferencia() throws IOException {
        Files.writeString(escenario.resolve("operaciones.jsonl"), "{\"op\": \"consultaQueEscribe\"}\n");
        Files.writeString(escenario.resolve("esperado.jsonl"), "{\"status\": \"ok\"}\n");

        assertThat(runner.ejecutar(new Escenario(escenario), proyecto)).singleElement()
                .satisfies(diferencia -> assertThat(diferencia).contains("bitácora"));
    }

    /** Responde ok pero escribe en la bitácora: lo que una consulta nunca debe hacer. */
    private static final class ConsultaQueEscribe implements Operation {

        private static final OperationId NOMBRE = new OperationId("consultaQueEscribe");

        @Override
        public boolean answersTo(OperationId name) {
            return NOMBRE.equals(name);
        }

        @Override
        public <T> T describeOn(OperationDescriber<T> describer) {
            return describer.describe(NOMBRE, "Escribe en la bitácora.", ParameterSpec.none());
        }

        @Override
        public Outcome execute(Workspace workspace, OperationRequest request) {
            try {
                Files.writeString(workspace.protocolFile("audit.jsonl"), "{\"no\":\"deberia\"}\n");
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return new Ok(NOMBRE, Map.of());
        }
    }
}
