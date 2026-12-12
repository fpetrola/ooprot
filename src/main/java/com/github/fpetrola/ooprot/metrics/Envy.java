package com.github.fpetrola.ooprot.metrics;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Un método que envidia los datos de otra clase: su nombre, los datos que usa (por sí y por sus métodos
 * propios) y la clase que más datos le aporta, que es donde debería vivir el comportamiento.
 */
public final class Envy {

    private final String member;
    private final String selector;
    private final DataUse use;

    Envy(String member, String selector, DataUse use) {
        this.member = member;
        this.selector = selector;
        this.use = use;
    }

    /** El miembro ({@code selector/aridad}) en que se encontró. */
    public String member() {
        return member;
    }

    /** El selector del método envidioso. */
    public String selector() {
        return selector;
    }

    /** El nombre calificado de la clase que más datos le aporta. */
    public String provider() {
        return use.dominantProvider().map(Map.Entry::getKey).orElseThrow();
    }

    /** {@code {"class", "method", "LAA", "ATFD", "FDP", "provider", "foreignData"}} (la forma de mcp2.md). */
    public Map<String, Object> evidenceIn(String qualifiedClass) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", qualifiedClass);
        evidence.put("method", selector);
        evidence.put("LAA", use.locality().asJson());
        evidence.put("ATFD", use.foreignCount());
        evidence.put("FDP", use.providerCount());
        evidence.put("provider", provider());
        evidence.put("foreignData", use.foreignDataAsJson());
        return evidence;
    }

    /** "El método usa 4 datos de 'Carrito' y ninguno propio." */
    public String reason() {
        String simple = provider().substring(provider().lastIndexOf('.') + 1);
        int fromProvider = use.dominantProvider().map(Map.Entry::getValue).orElse(0);
        int others = use.foreignCount() - fromProvider;
        String local = use.localCount() == 0 ? "ninguno propio" : "solo " + use.localCount() + " propio"
                + (use.localCount() == 1 ? "" : "s");
        return "El método usa " + fromProvider + " dato" + (fromProvider == 1 ? "" : "s") + " de '" + simple + "'"
                + (others == 0 ? "" : " (y " + others + " de otras clases)") + " y " + local + ".";
    }
}
