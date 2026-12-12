package com.github.fpetrola.ooprot.metrics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Métricas de una clase (D-036): TCC, WOC, WMC y ATFD, y las de cada uno de sus métodos. */
public final class ClassMetrics {

    private final Ratio tcc;
    private final Ratio woc;
    private final int wmc;
    private final int atfd;
    private final List<MethodMetrics> methods;

    ClassMetrics(Ratio tcc, Ratio woc, int wmc, int atfd, List<MethodMetrics> methods) {
        this.tcc = tcc;
        this.woc = woc;
        this.wmc = wmc;
        this.atfd = atfd;
        this.methods = List.copyOf(methods);
    }

    /** {@code {"tcc", "woc", "wmc", "atfd"}}: la forma de {@code metrics.before}/{@code after} de {@code applied}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("tcc", tcc.asJson());
        json.put("woc", woc.asJson());
        json.put("wmc", wmc);
        json.put("atfd", atfd);
        return Collections.unmodifiableMap(json);
    }

    /** La forma corta más {@code methods[]} con las métricas de cada método. */
    public Map<String, Object> asDetailedJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>(asJsonObject());
        json.put("methods", methods.stream().map(MethodMetrics::asJsonObject).toList());
        return Collections.unmodifiableMap(json);
    }

    @Override
    public String toString() {
        return "ClassMetrics" + asJsonObject();
    }
}
