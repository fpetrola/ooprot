package com.github.fpetrola.ooprot.metrics;

/**
 * La estrategia de detección de la envidia de Lanza y Marinescu (D-061, D-062): un método envidia si sus
 * datos propios son pocos (LAA &lt; ONE THIRD) y usa muchos datos ajenos de pocas clases (ATFD &gt; FEW y
 * FDP &lt;= FEW), o si una sola clase le aporta más de FEW datos aunque haya otras (el proveedor dominante;
 * inflar FDP con un proveedor irrelevante no la esconde, E-042).
 */
public final class EnvyStrategy {

    private final int fewForeignData;
    private final double localityBelow;
    private final int fewProviders;

    public EnvyStrategy(int fewForeignData, double localityBelow, int fewProviders) {
        this.fewForeignData = fewForeignData;
        this.localityBelow = localityBelow;
        this.fewProviders = fewProviders;
    }

    boolean judges(DataUse use) {
        if (use.foreignCount() == 0 || !use.locality().isBelow(localityBelow)) {
            return false;
        }
        boolean concentrated = use.foreignCount() > fewForeignData && use.providerCount() <= fewProviders;
        boolean dominated = use.dominantProvider().filter(provider -> provider.getValue() > fewForeignData).isPresent();
        return concentrated || dominated;
    }
}
