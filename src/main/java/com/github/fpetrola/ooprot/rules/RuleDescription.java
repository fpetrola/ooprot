package com.github.fpetrola.ooprot.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.outcome.RuleId;

/**
 * Lo que toda regla declara de sí misma (mcp1.md, "Validación"; plan §5.2): id, descripción, ámbito,
 * severidad, tipo (determinística o heurística) y su evasión más barata con el id del catálogo de
 * evasiones que la sigue. Es también la fábrica de sus violaciones, para que lleven siempre el id y la
 * severidad de la regla.
 */
public final class RuleDescription {

    private final RuleId id;
    private final String description;
    private final Scope scope;
    private final Severity severity;
    private final RuleKind kind;
    private final String cheapestEvasion;

    /**
     * @param cheapestEvasion la forma más barata de esquivar la regla y qué la bloquea (o qué fase lo
     *                        hará), con el id de {@code EVASIONS.md}
     */
    public RuleDescription(RuleId id, String description, Scope scope, Severity severity, RuleKind kind,
            String cheapestEvasion) {
        if (description.isBlank() || cheapestEvasion.isBlank()) {
            throw new IllegalArgumentException("La regla " + id + " tiene que declarar su descripción y su evasión más barata");
        }
        this.id = id;
        this.description = description;
        this.scope = scope;
        this.severity = severity;
        this.kind = kind;
        this.cheapestEvasion = cheapestEvasion;
    }

    /** Una violación de esta regla sobre una clase del dominio (nombre calificado). */
    public Violation violation(String qualifiedClass, String reason) {
        return Violation.of(id, severity, qualifiedClass, reason);
    }

    /** {@code {id, description, scope, severity, kind, cheapestEvasion}}. */
    public Map<String, Object> asJsonObject() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", id.toString());
        json.put("description", description);
        json.put("scope", scope.toString());
        json.put("severity", severity.toString());
        json.put("kind", kind.toString());
        json.put("cheapestEvasion", cheapestEvasion);
        return Collections.unmodifiableMap(json);
    }

    @Override
    public String toString() {
        return id + " (" + scope + ", " + severity + ", " + kind + ")";
    }
}
