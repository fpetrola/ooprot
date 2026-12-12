package com.github.fpetrola.ooprot.escenario;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.AgregarMiembroDePrueba;
import com.github.fpetrola.ooprot.pipeline.CrearClaseDePrueba;
import com.github.fpetrola.ooprot.pipeline.PipelinedOperation;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;

/**
 * Los escenarios de {@code escenarios/reglas/<REGLA>/{rechaza,acepta}-*} (Fases 3 y 4): cada regla base o de diseño
 * rechaza su caso procedural en una escritura real (pipeline completo, javac en memoria, {@code src/}
 * intacto) y deja pasar el caso OOP vecino.
 */
class EscenariosDeReglasTest {

    private final WritePipeline pipeline = new WritePipeline(new InMemoryCompiler(),
            Profile.DOMAIN.rulesWith(RuleSettings.defaults()));
    private final ScenarioRunner runner = new ScenarioRunner(new OperationCatalog(List.of(
            new PipelinedOperation<>(new CrearClaseDePrueba(), pipeline),
            new PipelinedOperation<>(new AgregarMiembroDePrueba(), pipeline))));

    @TestFactory
    Stream<DynamicTest> escenariosDeReglas() {
        return Stream.of("NAMING", "RESERVED_SELECTOR", "PRIMITIVE_COLLABORATOR", "EMPTY_VALUE_OBJECT", "LAW_OF_DEMETER",
                "BODY_SUBSET", "FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS", "ANTI_FRAGMENTATION").flatMap(regla -> runner.testsDelGrupo("/escenarios/reglas/" + regla));
    }
}
