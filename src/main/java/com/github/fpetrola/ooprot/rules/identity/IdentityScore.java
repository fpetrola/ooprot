package com.github.fpetrola.ooprot.rules.identity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.config.RuleSettings;

/**
 * El puntaje de identidad de un tipo o de un campo (plan §8.6): la suma de los pesos de la evidencia encontrada, con
 * los pesos y los umbrales de la config protegida ({@code rules.identity}). Las familias: A (ficha opaca), B1 (palabra
 * del léxico), B2 (correlación del nombre con otro tipo), C3 (referencia por valor), C4 (acuñación). Inmutable.
 *
 * <p>Con los pesos por defecto (A 2, B1 1, B2 2, C3 2, C4 1; señal desde 3, rechazo desde 4) la tabla de §8.6 queda
 * así: A + B2 y A + C3 rechazan; A + B1 y A + C4 son señal (D-123: la sucesión sola también la tienen las escalas,
 * L-019); A sola no dice nada.
 */
final class IdentityScore {

    /** Una pieza de evidencia: su familia, qué se vio y cuánto pesa. */
    record Evidence(String family, String detail, int weight) {
    }

    private final RuleSettings settings;
    private final List<Evidence> evidence;

    IdentityScore(RuleSettings settings) {
        this(settings, List.of());
    }

    private IdentityScore(RuleSettings settings, List<Evidence> evidence) {
        this.settings = settings;
        this.evidence = List.copyOf(evidence);
    }

    IdentityScore opaque(String detail) {
        return with("A", detail, settings.identityWeightOpaqueToken());
    }

    IdentityScore affix(String detail) {
        return with("B1", detail, settings.identityWeightNameAffix());
    }

    IdentityScore correlation(String detail) {
        return with("B2", detail, settings.identityWeightNameCorrelation());
    }

    IdentityScore referenceByValue(String detail) {
        return with("C3", detail, settings.identityWeightReferenceByValue());
    }

    IdentityScore minting(String detail) {
        return with("C4", detail, settings.identityWeightMinting());
    }

    /** El mismo puntaje con la evidencia de otro. */
    IdentityScore plus(IdentityScore other) {
        List<Evidence> joined = new ArrayList<>(evidence);
        joined.addAll(other.evidence);
        return new IdentityScore(settings, joined);
    }

    private IdentityScore with(String family, String detail, int weight) {
        List<Evidence> extended = new ArrayList<>(evidence);
        extended.add(new Evidence(family, detail, weight));
        return new IdentityScore(settings, extended);
    }

    int total() {
        return evidence.stream().mapToInt(Evidence::weight).sum();
    }

    boolean has(String family) {
        return evidence.stream().anyMatch(piece -> piece.family().equals(family));
    }

    boolean rejects() {
        return total() >= settings.identityRejectAt();
    }

    boolean reviews() {
        return total() >= settings.identityReviewAt();
    }

    /** {@code {score, rejectAt, reviewAt, evidence: {familia: detalle}}}, para la evidencia de la violación. */
    Map<String, Object> asEvidence() {
        Map<String, Object> pieces = new LinkedHashMap<>();
        evidence.forEach(piece -> pieces.merge(piece.family(), piece.detail(), (a, b) -> a + "; " + b));
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("score", total());
        json.put("reviewAt", settings.identityReviewAt());
        json.put("rejectAt", settings.identityRejectAt());
        json.put("evidence", pieces);
        return json;
    }

    /** La evidencia en palabras, para el {@code reason}. */
    String inWords() {
        return String.join(", ", evidence.stream().map(Evidence::detail).toList());
    }

    @Override
    public String toString() {
        return total() + " " + evidence;
    }
}
