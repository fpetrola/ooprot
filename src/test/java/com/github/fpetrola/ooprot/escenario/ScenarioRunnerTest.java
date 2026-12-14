package com.github.fpetrola.ooprot.escenario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.JournaledOperation;
import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Timings;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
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

    /**
     * Plan, Fase 6, test 1: la bitácora de una corrida del laboratorio se convierte en un escenario que el runner rejuega
     * con el mismo resultado en cada paso (aplicados, rechazos con su regla, escalaciones y cierres de sesión). Desde la
     * Fase 7 el rejuego difiere exactamente en los pasos donde la corrida dejó pasar un leak de identidad: los dos
     * {@code validateSession} (16 y 26) ya no cierran por el {@code Item(String isbn, ...)} de E-090
     * ({@code DISGUISED_IDENTITY/RAW_REFERENCE}), el {@code Libro} con {@code tieneIsbn} como única operación (18) es
     * E-092 ({@code EMPTY_VALUE_OBJECT}), y por eso el paso 19, que antes chocaba con ese {@code Libro}, ahora se aplica.
     * Desde el tramo 8b el paso 10 ({@code Carrito} con {@code listar} que convierte cada elemento a texto, E-091) es un
     * getter ({@code PRECONDITION_FAILED/ACCESSOR}); sin ese {@code Carrito}, los pasos 13 a 15 y 17 dan otro resultado.
     * Desde D-152 el paso 19 ({@code Libro.seTitula(String)} con {@code titulo.equalsIgnoreCase(buscado.strip())}) es
     * {@code PRIMITIVE_RECOGNITION}; sin ese {@code Libro}, la {@code Canasta} del paso 22 no compila y el paso 24 no
     * encuentra la clase.
     */
    @Test
    void rejuegaUnEscenarioArmadoDesdeLaBitacoraDeUnaCorrida(@TempDir Path desdeLaBitacora) {
        BitacoraComoEscenario.escribir(Path.of("lab/corridas/2026-12-12-R-01-R-04-simulada/R-01/audit.jsonl"), desdeLaBitacora);
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        ScenarioRunner deProduccion = new ScenarioRunner(OperationCatalog.production(reglas,
                new WritePipeline(new InMemoryCompiler(), reglas)));

        Escenario escenario = new Escenario(desdeLaBitacora);

        assertThat(escenario.pasos()).hasSize(26);
        List<String> diferencias = deProduccion.ejecutar(escenario, proyecto);
        assertThat(diferencias).extracting(diferencia -> diferencia.substring(0, diferencia.indexOf(')') + 1))
                .containsExactly("paso 10 (defineConcept)", "paso 13 (addCollaborator)", "paso 14 (defineMessage)",
                        "paso 15 (defineMessage)", "paso 16 (validateSession)", "paso 17 (defineConcept)",
                        "paso 18 (defineValueObject)", "paso 19 (defineValueObject)", "paso 22 (defineConcept)",
                        "paso 24 (defineMessage)", "paso 26 (validateSession)");
        assertThat(diferencias.get(0)).contains("rule=PRECONDITION_FAILED", "ACCESSOR");
        assertThat(diferencias.get(6)).contains("rule=EMPTY_VALUE_OBJECT", "comparación con un parámetro");
        assertThat(diferencias.get(7)).contains("rule=PRIMITIVE_RECOGNITION", "FIELD_COMPARED");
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

    /**
     * Una operación de control ({@code validateSession}, {@code escalate}) responde {@code ok} y deja su línea en la
     * bitácora (D-082): no es una consulta.
     */
    @Test
    void unaOperacionDeControlQueRespondeOkPuedeEscribirEnLaBitacora() throws IOException {
        ScenarioRunner conControl = new ScenarioRunner(new OperationCatalog(List.of(new ControlQueRespondeOk())));
        Files.writeString(escenario.resolve("operaciones.jsonl"), "{\"op\": \"controlQueRespondeOk\"}\n");
        Files.writeString(escenario.resolve("esperado.jsonl"), "{\"status\": \"ok\"}\n");

        assertThat(conControl.ejecutar(new Escenario(escenario), proyecto)).isEmpty();
        assertThat(proyecto.resolve(".oop-protocol/audit.jsonl")).isNotEmptyFile();
    }

    /** Una operación de control mínima: responde ok y la bitácora la escribe {@link JournaledOperation}. */
    private static final class ControlQueRespondeOk extends JournaledOperation {

        private static final OperationId NOMBRE = new OperationId("controlQueRespondeOk");

        ControlQueRespondeOk() {
            super(NOMBRE, "Responde ok.", ParameterSpec.none(), Clock.systemUTC());
        }

        @Override
        protected Outcome perform(Workspace workspace, OperationRequest request, Execution execution) {
            return new Ok(NOMBRE, Map.of());
        }
    }

    /** Fase 6, arrastre 4: un leak abierto que deja de reproducirse (el escenario pasa) es una falla en el build. */
    @Test
    void unLeakAbiertoQueYaNoSeReproduceFalla() {
        List<DynamicTest> tests = runner.testsQueSiguenEnRojoEn(List.of(escenario)).toList();

        assertThat(tests).singleElement().satisfies(test -> assertThatThrownBy(() -> test.getExecutable().execute())
                .isInstanceOf(AssertionError.class).hasMessageContaining("ya no reproduce"));
    }

    @Test
    void unLeakAbiertoQueSigueEnRojoPasa() throws Throwable {
        Files.writeString(escenario.resolve("esperado.jsonl"), "{\"status\": \"rejected\", \"rule\": \"NAMING\"}\n");

        runner.testsQueSiguenEnRojoEn(List.of(escenario)).toList().getFirst().getExecutable().execute();
    }

    /** D-090: un paso puede esperar una señal ({@code "signal": REGLA}) en {@code signals[]} de un applied. */
    @Test
    void unPasoPuedeExigirUnaSenalNoBloqueante() throws IOException {
        ScenarioRunner conSenal = new ScenarioRunner(new OperationCatalog(List.of(new AplicaConSenal())));
        Files.writeString(escenario.resolve("operaciones.jsonl"), "{\"op\": \"aplicaConSenal\"}\n{\"op\": \"aplicaConSenal\"}\n");
        Files.writeString(escenario.resolve("esperado.jsonl"),
                "{\"status\": \"applied\", \"signal\": \"TYPE_CODE\"}\n{\"status\": \"applied\", \"signal\": \"NAMING\"}\n");

        assertThat(conSenal.ejecutar(new Escenario(escenario), proyecto)).singleElement()
                .satisfies(diferencia -> assertThat(diferencia).contains("paso 2", "señal NAMING"));
    }

    /** Se aplica sin escribir y deja una señal de revisión humana de TYPE_CODE. */
    private static final class AplicaConSenal implements Operation {

        private static final OperationId NOMBRE = new OperationId("aplicaConSenal");

        @Override
        public boolean answersTo(OperationId name) {
            return NOMBRE.equals(name);
        }

        @Override
        public <T> T describeOn(OperationDescriber<T> describer) {
            return describer.describe(NOMBRE, "Se aplica con una señal.", ParameterSpec.none());
        }

        @Override
        public Outcome execute(Workspace workspace, OperationRequest request) {
            return new Applied(NOMBRE, List.of(), Map.of(), Map.of(), Timings.none(),
                    List.of(Rejection.of(new RuleId("TYPE_CODE"), "Es un código de tipo.")));
        }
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
