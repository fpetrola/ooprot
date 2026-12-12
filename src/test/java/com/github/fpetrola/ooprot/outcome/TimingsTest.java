package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TimingsTest {

    @Test
    void registraLosMilisegundosDeCadaEtapaEnOrden() {
        Timings tiempos = Timings.none().with("parse", Duration.ofMillis(3)).with("compile", Duration.ofMillis(120));

        assertThat(tiempos.asJsonObject()).containsExactly(Map.entry("parse", 3L), Map.entry("compile", 120L));
    }

    @Test
    void agregarUnaEtapaNoModificaLosTiemposOriginales() {
        Timings vacios = Timings.none();
        vacios.with("parse", Duration.ofMillis(3));

        assertThat(vacios.asJsonObject()).isEmpty();
    }
}
