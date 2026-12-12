package com.github.fpetrola.ooprot.escenario;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.operation.query.DescribeModel;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;

/** Los escenarios de {@code escenarios/nucleo}: el pipeline de la Fase 1 con la operación de prueba. */
class EscenariosDelNucleoTest {

    private final ScenarioRunner runner = new ScenarioRunner(new OperationCatalog(List.of(new DescribeModel(),
            new PipelinedOperation<>(new CrearClaseDePrueba(), new WritePipeline(new InMemoryCompiler(), Profile.DOMAIN.rulesWith(RuleSettings.defaults()))))));

    @TestFactory
    Stream<DynamicTest> escenariosDelNucleo() {
        return runner.testsDelGrupo("/escenarios/nucleo");
    }
}
