package com.github.fpetrola.ooprot.outcome;

import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Milisegundos que tardó cada etapa del pipeline, en el orden en que corrieron. Inmutable. */
public final class Timings {

    private final Map<String, Long> millisByStage;

    private Timings(Map<String, Long> millisByStage) {
        this.millisByStage = Collections.unmodifiableMap(millisByStage);
    }

    public static Timings none() {
        return new Timings(new LinkedHashMap<>());
    }

    public Timings with(String stage, Duration elapsed) {
        Map<String, Long> extended = new LinkedHashMap<>(millisByStage);
        extended.put(stage, elapsed.toMillis());
        return new Timings(extended);
    }

    /** Representación JSON: {@code {"etapa": ms, ...}}. */
    public Map<String, Object> asJsonObject() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(millisByStage));
    }
}
