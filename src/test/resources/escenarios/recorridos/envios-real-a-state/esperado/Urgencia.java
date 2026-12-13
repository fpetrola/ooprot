package com.empresa.proyecto.domain;

import java.math.BigDecimal;
import java.util.Objects;

public final class Urgencia {

    public static final Urgencia NORMAL = new Urgencia(BigDecimal.ONE);

    public static final Urgencia EXPRES = new Urgencia(new BigDecimal("1.5"));

    private final BigDecimal recargo;

    public Urgencia(BigDecimal recargo) {
        if (!(recargo != null)) {
            throw new IllegalArgumentException("Urgencia: no se cumple recargo != null");
        }
        if (!(recargo.compareTo(BigDecimal.ONE) >= 0)) {
            throw new IllegalArgumentException("Urgencia: no se cumple recargo.compareTo(BigDecimal.ONE) >= 0");
        }
        this.recargo = recargo;
    }

    public Dinero recargar(Dinero costo) {
        return costo.multiplicarPor(recargo);
    }

    @Override
    public boolean equals(Object objeto) {
        return objeto instanceof Urgencia comparado && Objects.equals(this.recargo, comparado.recargo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.recargo);
    }
}
