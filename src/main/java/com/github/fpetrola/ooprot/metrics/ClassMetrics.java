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
    private final EffectiveInterface effectiveInterface;

    ClassMetrics(Ratio tcc, Ratio woc, int wmc, int atfd, List<MethodMetrics> methods, EffectiveInterface effectiveInterface) {
        this.effectiveInterface = effectiveInterface;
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

    /** Si es una clase dios según la estrategia (GOD_CLASS). */
    public boolean isGodClassBy(GodClassStrategy strategy) {
        return strategy.judges(atfd, wmc, tcc);
    }

    /** Si es una clase dios sin datos ajenos según la estrategia (GOD_CLASS/WITHOUT_FOREIGN_DATA, D-073). */
    public boolean isGodClassWithoutForeignDataBy(GodClassStrategy strategy) {
        return strategy.judgesWithoutForeignData(atfd, wmc, tcc, effectiveInterface.messages());
    }

    /** Los mensajes de instancia no privados. */
    public int publicMessages() {
        return effectiveInterface.messages();
    }

    /** Si es una clase de datos según la estrategia (DATA_CLASS), sobre su interfaz efectiva. */
    public boolean isDataClassBy(DataClassStrategy strategy) {
        return strategy.judges(effectiveInterface, wmc);
    }

    /** Los campos de instancia no privados: datos expuestos a todo el paquete (E-065). */
    public List<String> exposedFields() {
        return effectiveInterface.exposedFields();
    }

    /** La interfaz efectiva como evidencia: {@code {"woc", "publicData", "accessors", "publicFields", "wmc"}}. */
    public Map<String, Object> exposureEvidence() {
        Map<String, Object> evidence = new LinkedHashMap<>(effectiveInterface.asEvidence());
        evidence.put("wmc", wmc);
        return evidence;
    }

    /** Los métodos que envidian datos ajenos según la estrategia (FEATURE_ENVY), en orden de declaración. */
    public List<Envy> envyBy(EnvyStrategy strategy) {
        return methods.stream().map(method -> method.envyBy(strategy)).flatMap(java.util.Optional::stream).toList();
    }

    @Override
    public String toString() {
        return "ClassMetrics" + asJsonObject();
    }
}
