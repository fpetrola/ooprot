package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Un dato ajeno que usa un método: un atributo de instancia de otra clase (que no es la propia ni
 * una de sus superclases), leído o escrito directamente o a través de un accesor de esa clase. Es la
 * unidad que cuentan ATFD y FDP (D-036) y la evidencia que mostrarán las reglas de diseño.
 */
public final class ForeignDataAccess implements Comparable<ForeignDataAccess> {

    private static final Comparator<ForeignDataAccess> ORDER =
            Comparator.comparing((ForeignDataAccess access) -> access.owner).thenComparing(access -> access.attribute);

    private final String owner;
    private final String attribute;

    ForeignDataAccess(String owner, String attribute) {
        this.owner = owner;
        this.attribute = attribute;
    }

    String provider() {
        return owner;
    }

    /** {@code {"class": <dueño calificado>, "attribute": <campo>}}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("class", owner);
        json.put("attribute", attribute);
        return Collections.unmodifiableMap(json);
    }

    @Override
    public int compareTo(ForeignDataAccess other) {
        return ORDER.compare(this, other);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ForeignDataAccess that && owner.equals(that.owner) && attribute.equals(that.attribute);
    }

    @Override
    public int hashCode() {
        return 31 * owner.hashCode() + attribute.hashCode();
    }

    @Override
    public String toString() {
        return owner + "." + attribute;
    }
}
