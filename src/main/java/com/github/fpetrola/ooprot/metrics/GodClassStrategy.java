package com.github.fpetrola.ooprot.metrics;

/**
 * La estrategia de detección de la clase dios de Lanza y Marinescu (D-061): usa datos ajenos
 * (ATFD &gt; FEW), es muy compleja (WMC &gt;= VERY HIGH) y poco cohesiva (TCC &lt; ONE THIRD). Sin pares de
 * métodos visibles TCC no aplica y la clase no se juzga.
 */
public final class GodClassStrategy {

    private final int fewForeignData;
    private final int veryHighComplexity;
    private final double cohesionBelow;
    private final int manyPublicMessages;

    /**
     * @param manyPublicMessages para la variante sin datos ajenos (D-073): desde cuántos mensajes públicos
     *                           una clase compleja y poco cohesiva concentra demasiadas responsabilidades
     */
    public GodClassStrategy(int fewForeignData, int veryHighComplexity, double cohesionBelow, int manyPublicMessages) {
        this.manyPublicMessages = manyPublicMessages;
        this.fewForeignData = fewForeignData;
        this.veryHighComplexity = veryHighComplexity;
        this.cohesionBelow = cohesionBelow;
    }

    boolean judges(int atfd, int wmc, Ratio tcc) {
        return atfd > fewForeignData && wmc >= veryHighComplexity && tcc.isBelow(cohesionBelow);
    }

    /** La variante sin datos ajenos (D-073): muy compleja, poco cohesiva y con muchos mensajes públicos. */
    boolean judgesWithoutForeignData(int atfd, int wmc, Ratio tcc, int publicMessages) {
        return atfd <= fewForeignData && wmc >= veryHighComplexity && tcc.isBelow(cohesionBelow)
                && publicMessages >= manyPublicMessages;
    }
}
