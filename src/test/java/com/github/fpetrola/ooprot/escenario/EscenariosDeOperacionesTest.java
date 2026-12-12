package com.github.fpetrola.ooprot.escenario;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;

/**
 * Los escenarios de {@code escenarios/operaciones/<operación>/*} y el recorrido de TusLibros (Fase 4): las
 * operaciones de modelado y comportamiento del catálogo de producción, por el pipeline completo.
 */
class EscenariosDeOperacionesTest {

    private static final RuleSet REGLAS = Profile.DOMAIN.rulesWith(RuleSettings.defaults());

    private final ScenarioRunner runner = new ScenarioRunner(OperationCatalog.production(REGLAS,
            new WritePipeline(new InMemoryCompiler(), REGLAS)));

    @TestFactory
    Stream<DynamicTest> escenariosDeOperaciones() {
        return Stream.concat(Stream.of("defineValueObject", "defineConcept", "defineMessage", "addCollaborator")
                        .flatMap(operacion -> runner.testsDelGrupo("/escenarios/operaciones/" + operacion)),
                runner.testsDelGrupo("/escenarios/recorridos"));
    }
}
