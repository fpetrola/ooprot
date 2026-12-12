package com.github.fpetrola.ooprot.rules.design;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.metrics.ClassMetrics;
import com.github.fpetrola.ooprot.metrics.GodClassStrategy;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code GOD_CLASS} (Fase 4): una clase que concentra lógica (WMC alto), poco cohesiva (TCC bajo) y que usa
 * datos ajenos (ATFD). Estrategia de Lanza y Marinescu con los umbrales de {@code rules.godClass}
 * ({@code ATFD > 5}, {@code WMC >= 47}, {@code TCC < 1/3}; D-061). El WMC de D-049 incluye constructores,
 * inicializadores y tipos anidados; el umbral se calibró con el corpus (ninguna clase legítima lo alcanza).
 *
 * <p>Con ATFD es inalcanzable en un dominio gobernado: antes de juntar más de cinco datos ajenos, cada
 * acceso tropieza con {@code FEATURE_ENVY}, {@code DATA_CLASS} o {@code ACCESSOR} (D-073). Por eso hay una
 * variante sin datos ajenos ({@code WITHOUT_FOREIGN_DATA}: {@code WMC >= 47}, {@code TCC < 1/3} y al menos
 * {@code rules.godClass.manyPublicMessages} (10) mensajes públicos) que pide revisión humana y no bloquea
 * (provisoria, E-081 abierta para la Fase 8).
 *
 * <p><b>Evasión más barata</b> (E-044, abierta): un campo trivial que todos los métodos tocan
 * ({@code contador++}) conecta todos los pares y sube TCC.
 */
public final class GodClass implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("GOD_CLASS"),
            "Una clase no concentra mucha lógica poco cohesiva sobre datos ajenos (ATFD, WMC y TCC de Lanza y Marinescu).",
            Scope.CLASS, Severity.ERROR, RuleKind.HEURISTIC,
            "E-044: un campo trivial que tocan todos los métodos sube TCC; queda abierta (pesar los atributos"
                    + " compartidos).");

    private final GodClassStrategy strategy;

    public GodClass(RuleSettings settings) {
        this.strategy = new GodClassStrategy(settings.godClassFewForeignData(), settings.godClassVeryHighComplexity(),
                settings.godClassCohesionBelow(), settings.godClassManyPublicMessages());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        ClassMetrics metrics = type.metrics();
        if (metrics.isGodClassWithoutForeignDataBy(strategy)) {
            return List.of(withoutForeignData(type, metrics));
        }
        if (!metrics.isGodClassBy(strategy)) {
            return List.of();
        }
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", type.toString());
        evidence.putAll(metrics.asJsonObject());
        return List.of(type.violation(DESCRIPTION, "La clase concentra mucha lógica (WMC " + metrics.asJsonObject().get("wmc")
                        + ") poco cohesiva (TCC " + metrics.asJsonObject().get("tcc") + ") y usa "
                        + metrics.asJsonObject().get("atfd") + " datos de otras clases.", evidence)
                .requiring("Separar cada grupo de métodos que comparte datos en un concepto propio (defineConcept con esos"
                        + " colaboradores) y llevar cada cálculo a la clase dueña de los datos que usa (defineMessage).")
                .notValid("repartir la lógica en métodos privados", "tocar un mismo campo desde todos los métodos",
                        "crear clases sin estado que reciban todo por parámetro")
                .suggesting("defineConcept", type.toString(), "Una responsabilidad por concepto."));
    }

    private static Violation withoutForeignData(InspectedType type, ClassMetrics metrics) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", type.toString());
        evidence.putAll(metrics.asJsonObject());
        evidence.put("publicMessages", metrics.publicMessages());
        return type.violation(DESCRIPTION, "La clase concentra mucha lógica (WMC " + metrics.asJsonObject().get("wmc")
                        + ") poco cohesiva (TCC " + metrics.asJsonObject().get("tcc") + ") detrás de "
                        + metrics.publicMessages() + " mensajes públicos, aunque no use datos ajenos.", evidence)
                .withSubcode("WITHOUT_FOREIGN_DATA")
                .requiring("Revisión humana: si los grupos de mensajes que comparten campos son responsabilidades"
                        + " distintas, separar cada grupo en un concepto propio (defineConcept con esos colaboradores).")
                .notValid("repartir la lógica en métodos privados", "tocar un mismo campo desde todos los métodos")
                .suggesting("defineConcept", type.toString(), "Una responsabilidad por concepto.")
                .withSeverity(Severity.HUMAN_REVIEW);
    }
}
