package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class RuleIdTest {

    @Test
    void dosIdsConElMismoNombreSonIguales() {
        assertThat(new RuleId("FEATURE_ENVY")).isEqualTo(new RuleId("FEATURE_ENVY"))
                .hasSameHashCodeAs(new RuleId("FEATURE_ENVY"))
                .isNotEqualTo(new RuleId("GOD_CLASS"));
    }

    @Test
    void seRepresentaComoSuNombre() {
        assertThat(new RuleId("LAW_OF_DEMETER")).hasToString("LAW_OF_DEMETER");
    }

    @Test
    void rechazaUnNombreQueNoEstaEnMayusculasConGuionesBajos() {
        assertThatThrownBy(() -> new RuleId("")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RuleId("featureEnvy")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RuleId("FEATURE-ENVY")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RuleId("_FEATURE")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RuleId("FEATURE ENVY")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lasReglasDeSistemaSonConstantes() {
        assertThat(RuleId.INVALID_INPUT).hasToString("INVALID_INPUT");
        assertThat(RuleId.PRECONDITION_FAILED).hasToString("PRECONDITION_FAILED");
        assertThat(RuleId.COMPILE_FAILED).hasToString("COMPILE_FAILED");
        assertThat(RuleId.UNRESOLVED_TYPE).hasToString("UNRESOLVED_TYPE");
        assertThat(RuleId.NOT_AVAILABLE_IN_PHASE).hasToString("NOT_AVAILABLE_IN_PHASE");
        assertThat(RuleId.INTERNAL_ERROR).hasToString("INTERNAL_ERROR");
    }

    @Test
    void unRechazoLlevaElIdDeSuReglaComoTexto() {
        Map<String, Object> respuesta = new Rejected(new OperationId("defineMessage"),
                java.util.List.of(Rejection.of(new RuleId("FEATURE_ENVY"), "envidia"))).renderOn(new RespuestaCapturada());

        assertThat(respuesta).containsEntry("rule", "FEATURE_ENVY");
    }
}
