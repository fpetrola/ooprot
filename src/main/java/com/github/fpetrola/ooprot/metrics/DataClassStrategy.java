package com.github.fpetrola.ooprot.metrics;

/**
 * La estrategia de detección de la clase de datos de Lanza y Marinescu (D-061, D-063): su interfaz es
 * mayormente datos (WOC &lt; ONE THIRD sobre la interfaz efectiva) y expone muchos datos con poca
 * complejidad (NOPA + NOAM &gt; FEW y WMC &lt; HIGH, o NOPA + NOAM &gt; MANY y WMC &lt; VERY HIGH).
 */
public final class DataClassStrategy {

    private final double weightBelow;
    private final int fewPublicData;
    private final int manyPublicData;
    private final int highComplexity;
    private final int veryHighComplexity;

    public DataClassStrategy(double weightBelow, int fewPublicData, int manyPublicData, int highComplexity,
            int veryHighComplexity) {
        this.weightBelow = weightBelow;
        this.fewPublicData = fewPublicData;
        this.manyPublicData = manyPublicData;
        this.highComplexity = highComplexity;
        this.veryHighComplexity = veryHighComplexity;
    }

    boolean judges(EffectiveInterface effective, int wmc) {
        int exposed = effective.publicData();
        return effective.weight().isBelow(weightBelow)
                && (exposed > fewPublicData && wmc < highComplexity || exposed > manyPublicData && wmc < veryHighComplexity);
    }
}
