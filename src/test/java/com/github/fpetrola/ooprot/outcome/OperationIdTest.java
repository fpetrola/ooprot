package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class OperationIdTest {

    @Test
    void dosIdentificadoresConElMismoNombreSonIguales() {
        assertThat(new OperationId("describeModel")).isEqualTo(new OperationId("describeModel"))
                .hasSameHashCodeAs(new OperationId("describeModel"));
    }

    @Test
    void seRepresentaComoSuNombre() {
        assertThat(new OperationId("defineConcept")).hasToString("defineConcept");
    }

    @Test
    void rechazaUnNombreQueNoEsUnIdentificadorEnCamelCase() {
        assertThatThrownBy(() -> new OperationId("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OperationId("Describe")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OperationId("describe-model")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new OperationId("describe model")).isInstanceOf(IllegalArgumentException.class);
    }
}
