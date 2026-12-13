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
                "PRIMITIVE_COLLABORATOR", "EMPTY_VALUE_OBJECT", "TYPE_CODE", "BODY_SUBSET", "FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS",
                "ANTI_FRAGMENTATION", "TYPE_FLAG", "LAW_OF_DEMETER", "NAMING");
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
    void lasReglasBaseSonDeterministasLasDeDisenoHeuristicasYTodasBloqueanSalvoTypeCode() {
        List<String> diseno = List.of("FEATURE_ENVY", "DATA_CLASS", "GOD_CLASS", "ANTI_FRAGMENTATION");
        assertThat(fichas).allSatisfy(ficha -> {
            assertThat(ficha.get("kind")).isEqualTo(diseno.contains(ficha.get("id")) ? "heuristic" : "deterministic");
            // D-090: TYPE_CODE es revisión humana hasta la Fase 9b; D-104 (provisoria): TYPE_FLAG también.
            assertThat(ficha.get("severity")).isEqualTo(List.of("TYPE_CODE", "TYPE_FLAG").contains(ficha.get("id"))
                    ? "human_review" : "error");
        });
    }

    private static List<Map<String, Object>> fichasDelPerfil() {
        List<Map<String, Object>> fichas = new ArrayList<>();
        Profile.DOMAIN.rulesWith(RuleSettings.defaults()).forEachRule(regla -> fichas.add(regla.description().asJsonObject()));
        return fichas;
    }
}
