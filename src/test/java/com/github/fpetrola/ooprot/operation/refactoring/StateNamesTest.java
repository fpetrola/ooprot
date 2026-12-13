package com.github.fpetrola.ooprot.operation.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.RuleSettings;

/**
 * Fase 9b, paso 4: los nombres de los implementadores de {@code replaceTypeCodeWithState} se derivan de la constante
 * ({@code EN_CAMINO} da {@code EnCamino}), sin sufijos ni prefijos y sin desambiguar en silencio. Todos los problemas
 * van juntos; {@code states[].name} los resuelve.
 */
class StateNamesTest {

    private static final Set<String> DOMINIO = Set.of("Envio", "Pedido", "EstadoEnvio", "Dinero");

    @Test
    void derivaElNombreDeLaConstante() {
        assertThat(StateNames.derive("EN_CAMINO")).isEqualTo("EnCamino");
        assertThat(StateNames.derive("ASIGNADO")).isEqualTo("Asignado");
        assertThat(StateNames.derive("EN__CAMINO_2")).isEqualTo("EnCamino2");
    }

    @Test
    void losNombresDelCasoRealNoTienenProblemas() {
        StateNames nombres = new StateNames(List.of("ASIGNADO", "RETIRADO", "EN_CAMINO", "ENTREGADO"), Map.of());

        assertThat(nombres.names()).containsExactly(Map.entry("ASIGNADO", "Asignado"), Map.entry("RETIRADO", "Retirado"),
                Map.entry("EN_CAMINO", "EnCamino"), Map.entry("ENTREGADO", "Entregado"));
        assertThat(nombres.problems(DOMINIO, "EstadoEnvio", "EstadoEnvio", RuleSettings.defaults())).isEmpty();
    }

    @Test
    void rechazaJuntosJavaLangUnNombreUsadoUnaPalabraDelLexicoYDosIguales() {
        StateNames nombres = new StateNames(List.of("ERROR", "PEDIDO", "ESTADO_MANAGER", "EN_CAMINO", "EN__CAMINO",
                "ESTADO_ENVIO", "_1"), Map.of());

        List<Map<String, Object>> problemas = nombres.problems(DOMINIO, "Fase", "EstadoEnvio", RuleSettings.defaults());

        assertThat(problemas).extracting(problema -> problema.get("constant")).containsExactly("ERROR", "PEDIDO",
                "ESTADO_MANAGER", "EN_CAMINO", "EN__CAMINO", "ESTADO_ENVIO", "_1");
        assertThat(problemas).allSatisfy(problema -> assertThat(problema).containsKeys("constant", "derived", "problem"));
        assertThat(problemas.getFirst()).containsEntry("derived", "Error");
        assertThat(String.valueOf(problemas.getFirst().get("problem"))).contains("java.lang");
        assertThat(String.valueOf(problemas.get(1).get("problem"))).contains("dominio");
        assertThat(String.valueOf(problemas.get(2).get("problem"))).contains("Manager");
        assertThat(String.valueOf(problemas.get(3).get("problem"))).contains("EN__CAMINO");
        assertThat(String.valueOf(problemas.get(5).get("problem"))).contains("rol");
    }

    @Test
    void losNombresPedidosResuelvenLosProblemas() {
        StateNames nombres = new StateNames(List.of("ERROR", "PEDIDO"), Map.of("ERROR", "Fallido", "PEDIDO", "Solicitado"));

        assertThat(nombres.names()).containsExactly(Map.entry("ERROR", "Fallido"), Map.entry("PEDIDO", "Solicitado"));
        assertThat(nombres.problems(DOMINIO, "Fase", "EstadoDePedido", RuleSettings.defaults())).isEmpty();
    }

    @Test
    void elCodigoDeTipoSeBorraAsiQueUnCasoPuedeLlamarseComoEl() {
        StateNames nombres = new StateNames(List.of("FASE", "OTRA"), Map.of());

        assertThat(nombres.problems(Set.of("Fase"), "Fase", "Etapa", RuleSettings.defaults())).isEmpty();
    }
}
