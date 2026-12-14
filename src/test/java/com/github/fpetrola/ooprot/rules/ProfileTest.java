package com.github.fpetrola.ooprot.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.github.fpetrola.ooprot.config.RuleSettings;

/** El perfil de dominio trae las reglas de la Fase 3, cada una con su ficha completa (plan, §5.6). */
class ProfileTest {

    private final List<Map<String, Object>> fichas = fichasDelPerfil();

    @Test
    void elPerfilDeDominioTraeLasReglasBaseYLasDeDiseno() {
        assertThat(fichas).extracting(ficha -> ficha.get("id")).containsExactly("NAMING", "RESERVED_SELECTOR",
                "PRIMITIVE_COLLABORATOR", "EMPTY_VALUE_OBJECT", "TYPE_CODE", "BODY_SUBSET", "TYPE_DISPATCH", "INTERNAL_LOOKUP_AS_COLLABORATION",
                "FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS", "ANTI_FRAGMENTATION", "TYPE_FLAG", "DISGUISED_ACCESSOR", "PER_FIELD_MESSAGES",
                "LAW_OF_DEMETER", "NAMING", "TYPE_FLAG", "DISGUISED_IDENTITY", "PRIMITIVE_RECOGNITION", "PARAMETERIZABLE_CLONES");
    }

    @Test
    void cadaReglaDeclaraAlcanceSeveridadTipoDescripcionYEvasionMasBarata() {
        assertThat(fichas).allSatisfy(ficha -> {
            assertThat(ficha).containsKeys("id", "description", "scope", "severity", "kind", "cheapestEvasion");
            assertThat(ficha.get("scope")).isIn("method", "class", "model");
            assertThat(ficha.get("severity")).isIn("error", "warning", "human_review");
            assertThat(ficha.get("kind")).isIn("deterministic", "heuristic");
            assertThat((String) ficha.get("cheapestEvasion")).isNotBlank();
        });
    }

    @Test
    void cadaReglaBaseCitaSuEvasionEnElCatalogo() {
        assertThat(fichas.subList(0, 6)).allSatisfy(ficha ->
                assertThat((String) ficha.get("cheapestEvasion")).matches("E-0\\d\\d: .*"));
    }

    @Test
    void lasReglasBaseSonDeterministasLasDeDisenoHeuristicasYTodasBloqueanSalvoTypeFlag() {
        // Fase 7: DISGUISED_IDENTITY es heurística (un puntaje, D-123); INTERNAL_LOOKUP_AS_COLLABORATION, determinística.
        // Tramo 8b: DISGUISED_ACCESSOR es heurística y solo da señales (human_review).
        List<String> diseno = List.of("FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS", "ANTI_FRAGMENTATION", "DISGUISED_IDENTITY",
                "DISGUISED_ACCESSOR");
        assertThat(fichas).allSatisfy(ficha -> {
            assertThat(ficha.get("kind")).isEqualTo(diseno.contains(ficha.get("id")) ? "heuristic" : "deterministic");
            // D-090 y D-115: TYPE_CODE bloquea desde el paso 8 de la Fase 9b; D-104 (definitiva desde el tramo 8a):
            // TYPE_FLAG es señal, también su subcódigo de modelo TYPE_LABEL (D-119); lo que bloquea es el consumidor
            // (TYPE_DISPATCH, P-25), cuya regla es error aunque el entero contra literales baje a señal por hallazgo.
            // Tramo 12e: PER_FIELD_MESSAGES es señal (warning, P-37 (a)); PARAMETERIZABLE_CLONES, error (decisión 3).
            assertThat(ficha.get("severity")).isEqualTo(List.of("TYPE_FLAG", "DISGUISED_ACCESSOR").contains(ficha.get("id"))
                    ? "human_review" : "PER_FIELD_MESSAGES".equals(ficha.get("id")) ? "warning" : "error");
        });
    }

    private static List<Map<String, Object>> fichasDelPerfil() {
        List<Map<String, Object>> fichas = new ArrayList<>();
        Profile.DOMAIN.rulesWith(RuleSettings.defaults()).forEachRule(regla -> fichas.add(regla.description().asJsonObject()));
        return fichas;
    }
}
