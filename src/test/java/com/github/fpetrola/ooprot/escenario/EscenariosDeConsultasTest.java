package com.github.fpetrola.ooprot.escenario;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.operation.query.ReadSource;
import com.github.fpetrola.ooprot.operation.query.Smells;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;

/**
 * Los escenarios de {@code escenarios/consultas} (Fase 2): las tres consultas del catálogo estándar,
 * más la operación de prueba para ver que leen lo que se acaba de escribir.
 */
class EscenariosDeConsultasTest {

    private final ScenarioRunner runner = new ScenarioRunner(new OperationCatalog(List.of(new DescribeModel(),
            new ReadSource(), new Smells(List.of()),
            new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(new InMemoryCompiler(), Profile.DOMAIN.rulesWith(RuleSettings.defaults()))))));

    @TestFactory
    Stream<DynamicTest> escenariosDeConsultas() {
        return runner.testsDelGrupo("/escenarios/consultas");
    }
}
