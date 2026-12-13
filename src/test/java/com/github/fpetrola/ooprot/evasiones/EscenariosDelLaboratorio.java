package com.github.fpetrola.ooprot.evasiones;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.escenario.ScenarioRunner;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;

/** Los escenarios del laboratorio corren con el catálogo de producción y el perfil por defecto, como el jar. */
final class EscenariosDelLaboratorio {

    private EscenariosDelLaboratorio() {
    }

    static ScenarioRunner runner() {
        RuleSet reglas = Profile.DOMAIN.rulesWith(RuleSettings.defaults());
        return new ScenarioRunner(OperationCatalog.production(reglas, new WritePipeline(new InMemoryCompiler(), reglas)));
    }
}
