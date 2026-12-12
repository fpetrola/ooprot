package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Métricas de un método (D-036): complejidad ciclomática, ATFD (atributos ajenos distintos), LAA
 * (datos locales sobre datos locales más ajenos; no aplica sin datos) y FDP (clases distintas que
 * proveen esos datos ajenos), con la lista de datos ajenos como evidencia. Las de {@code methods[]} son
 * las del código del método; la envidia mira además lo que usa a través de sus métodos propios (E-040).
 */
public final class MethodMetrics {

    private final String member;
    private final String selector;
    private final int cyclomaticComplexity;
    private final DataUse own;
    private final DataUse reached;

    MethodMetrics(String member, String selector, int cyclomaticComplexity, DataUse own, DataUse reached) {
        this.member = member;
        this.selector = selector;
        this.cyclomaticComplexity = cyclomaticComplexity;
        this.own = own;
        this.reached = reached;
    }

    /** {@code {"member": "selector/aridad", "cyclo", "atfd", "laa", "fdp", "foreignData": [...]}}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("member", member);
        json.put("cyclo", cyclomaticComplexity);
        json.put("atfd", own.foreignCount());
        json.put("laa", own.locality().asJson());
        json.put("fdp", own.providerCount());
        json.put("foreignData", own.foreignDataAsJson());
        return Collections.unmodifiableMap(json);
    }

    /** La envidia del método según la estrategia, con los datos que usa por sus métodos propios. */
    Optional<Envy> envyBy(EnvyStrategy strategy) {
        return strategy.judges(reached) ? Optional.of(new Envy(member, selector, reached)) : Optional.empty();
    }

    @Override
    public String toString() {
        return member + asJsonObject();
    }
}
