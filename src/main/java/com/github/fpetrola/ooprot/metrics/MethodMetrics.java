package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Métricas de un método (D-036): complejidad ciclomática, ATFD (atributos ajenos distintos), LAA
 * (datos locales sobre datos locales más ajenos; no aplica sin datos) y FDP (clases distintas que
 * proveen esos datos ajenos), con la lista de datos ajenos como evidencia.
 */
public final class MethodMetrics {

    private final String member;
    private final int cyclomaticComplexity;
    private final Set<ForeignDataAccess> foreignData;
    private final int localData;

    MethodMetrics(String member, int cyclomaticComplexity, Set<ForeignDataAccess> foreignData, int localData) {
        this.member = member;
        this.cyclomaticComplexity = cyclomaticComplexity;
        this.foreignData = Set.copyOf(foreignData);
        this.localData = localData;
    }

    /** {@code {"member": "selector/aridad", "cyclo", "atfd", "laa", "fdp", "foreignData": [...]}}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("member", member);
        json.put("cyclo", cyclomaticComplexity);
        json.put("atfd", foreignData.size());
        json.put("laa", Ratio.of(localData, localData + foreignData.size()).asJson());
        json.put("fdp", providers().size());
        json.put("foreignData", foreignData.stream().sorted().map(ForeignDataAccess::asJsonObject).toList());
        return Collections.unmodifiableMap(json);
    }

    private Set<String> providers() {
        Set<String> providers = new HashSet<>();
        foreignData.forEach(access -> access.addProviderTo(providers));
        return providers;
    }

    @Override
    public String toString() {
        return member + asJsonObject();
    }
}
