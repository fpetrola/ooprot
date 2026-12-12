package com.github.fpetrola.ooprot.rules.design;

import java.util.List;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.metrics.Envy;
import com.github.fpetrola.ooprot.metrics.EnvyStrategy;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code FEATURE_ENVY} (Fase 4): un método que usa más datos de otra clase que propios. Estrategia de
 * Lanza y Marinescu con los umbrales de la config protegida ({@code rules.featureEnvy}, D-061):
 * {@code LAA < 1/3} y ({@code ATFD > 2} y {@code FDP <= 2}, o un proveedor que aporta más de 2 datos). Los
 * datos se cuentan siguiendo las llamadas a métodos propios (E-040) y los accesores disfrazados (D-058).
 * Heurística: bloquea, con la evidencia de mcp2.md.
 *
 * <p><b>Evasión más barata</b> (E-015, abierta): pasar los datos ajenos como parámetros sueltos (el emisor
 * los lee y se los da); los parámetros no son datos de nadie. La cubre en parte la propia regla en el
 * emisor (que pasa a leer los datos) y {@code LAW_OF_DEMETER}.
 */
public final class FeatureEnvy implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("FEATURE_ENVY"),
            "Un método no usa más datos de otra clase que propios (LAA, ATFD y FDP de Lanza y Marinescu).",
            Scope.METHOD, Severity.ERROR, RuleKind.HEURISTIC,
            "E-015: pasar los datos ajenos como parámetros sueltos o en un Map/DTO; el emisor que los lee cae en la"
                    + " misma regla, y LAW_OF_DEMETER ataja las cadenas.");

    private final EnvyStrategy strategy;

    public FeatureEnvy(RuleSettings settings) {
        this.strategy = new EnvyStrategy(settings.featureEnvyFewForeignData(), settings.featureEnvyLocalityBelow(),
                settings.featureEnvyFewProviders());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        return type.metrics().envyBy(strategy).stream().map(envy -> violation(type, envy)).toList();
    }

    private Violation violation(InspectedType type, Envy envy) {
        String provider = envy.provider().substring(envy.provider().lastIndexOf('.') + 1);
        String owner = type.toString().substring(type.toString().lastIndexOf('.') + 1);
        return type.violation(DESCRIPTION, envy.reason(), envy.evidenceIn(type.toString()))
                .inMember(envy.member())
                .requiring("defineMessage(" + provider + ", '" + envy.selector() + "', ...) con el cálculo sobre los datos de "
                        + provider + ", y que " + owner + " le mande ese mensaje (moveMethod(" + owner + ", "
                        + envy.selector() + ", " + provider + ") cuando esté disponible).")
                .notValid("pasar los datos como parámetros sueltos o como Map/DTO", "crear otra clase sin estado",
                        "repartir el método en métodos privados")
                .suggesting("defineMessage", provider, "El comportamiento va donde están los datos que usa.");
    }
}
