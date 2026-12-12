package com.github.fpetrola.ooprot.outcome;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RejectedTest {

    private static final OperationId DEFINE_CONCEPT = new OperationId("defineConcept");

    private final Rejection precondicion = Rejection.of(Rejection.PRECONDITION_FAILED, "La clase ya existe.")
            .withSubcode("CLASS_EXISTS")
            .withEvidence(Map.of("class", "com.empresa.proyecto.domain.Carrito"))
            .requiring("Elegir otro nombre o usar defineMessage sobre la clase existente.")
            .notValid("borrar la clase existente");

    private final Rejection compilacion = Rejection.of(Rejection.COMPILE_FAILED, "No compila.");

    @Test
    void laPrimeraViolacionEsLaPrincipalYTodasVanEnViolations() {
        RespuestaCapturada escritor = new RespuestaCapturada();

        Map<String, Object> respuesta = new Rejected(DEFINE_CONCEPT, List.of(precondicion, compilacion)).renderOn(escritor);

        assertThat(escritor.fueFallo()).isTrue();
        assertThat(respuesta).containsExactly(
                Map.entry("op", "defineConcept"),
                Map.entry("status", "rejected"),
                Map.entry("rule", "PRECONDITION_FAILED"),
                Map.entry("evidence", List.of(Map.of("class", "com.empresa.proyecto.domain.Carrito"))),
                Map.entry("reason", "La clase ya existe."),
                Map.entry("required", "Elegir otro nombre o usar defineMessage sobre la clase existente."),
                Map.entry("not_valid", List.of("borrar la clase existente")),
                Map.entry("violations", List.of(
                        Map.of("rule", "PRECONDITION_FAILED", "subcode", "CLASS_EXISTS", "severity", "error",
                                "evidence", List.of(Map.of("class", "com.empresa.proyecto.domain.Carrito")),
                                "reason", "La clase ya existe.",
                                "required", "Elegir otro nombre o usar defineMessage sobre la clase existente.",
                                "not_valid", List.of("borrar la clase existente")),
                        Map.of("rule", "COMPILE_FAILED", "subcode", "", "severity", "error", "evidence", List.of(),
                                "reason", "No compila.", "required", "", "not_valid", List.of()))));
    }

    @Test
    void unRechazoSinViolacionesNoTieneSentido() {
        assertThatThrownBy(() -> new Rejected(DEFINE_CONCEPT, List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RejectedException(List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void laExcepcionDeRechazoSeConvierteEnElResultadoDeLaOperacion() {
        RejectedException rechazo = new RejectedException(precondicion);

        Map<String, Object> respuesta = rechazo.outcomeFor(DEFINE_CONCEPT).renderOn(new RespuestaCapturada());

        assertThat(respuesta).containsEntry("rule", "PRECONDITION_FAILED").containsEntry("op", "defineConcept");
        assertThat(rechazo).hasMessageContaining("PRECONDITION_FAILED").hasMessageContaining("La clase ya existe.");
    }

    @Test
    void unaRejectionEsInmutable() {
        Rejection base = Rejection.of(Rejection.INVALID_INPUT, "Falta el nombre.");
        base.withSubcode("MISSING");

        Map<String, Object> respuesta = new Rejected(DEFINE_CONCEPT, List.of(base)).renderOn(new RespuestaCapturada());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> violaciones = (List<Map<String, Object>>) respuesta.get("violations");
        assertThat(violaciones.getFirst()).containsEntry("subcode", "");
    }
}
