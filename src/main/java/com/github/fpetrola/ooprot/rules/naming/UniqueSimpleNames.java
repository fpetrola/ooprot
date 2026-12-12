package com.github.fpetrola.ooprot.rules.naming;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Severity;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code NAMING/DUPLICATE_SIMPLE_NAME}: dos tipos del dominio no pueden compartir el nombre simple, aunque
 * estén en subpaquetes distintos, porque el protocolo nombra las clases por nombre simple (D-024) y las
 * consultas no sabrían a cuál se refiere (D-045). Determinística. Solo bloquea la escritura que toca una
 * de las clases repetidas.
 *
 * <p><b>Evasión más barata</b>: ninguna conocida dentro del protocolo (los nombres se comparan exactos;
 * un nombre casi igual es otro concepto y lo juzga {@code NAMING}).
 */
public final class UniqueSimpleNames implements ModelRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(Naming.ID,
            "Dos tipos del dominio no comparten el nombre simple, aunque estén en subpaquetes distintos.",
            Scope.MODEL, Severity.ERROR, RuleKind.DETERMINISTIC,
            "Ninguna conocida: los nombres se comparan exactos; un nombre parecido es otro tipo y lo juzga NAMING.");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        Map<String, List<InspectedType>> bySimpleName = new LinkedHashMap<>();
        model.forEach(type -> bySimpleName.computeIfAbsent(type.declaration().getNameAsString(), unused -> new ArrayList<>())
                .add(type));
        List<Violation> violations = new ArrayList<>();
        bySimpleName.forEach((name, types) -> {
            if (types.size() > 1) {
                List<String> qualified = types.stream().map(InspectedType::toString).toList();
                types.forEach(type -> violations.add(type.violation(DESCRIPTION, "El nombre simple '" + name
                                + "' lo usan " + types.size() + " tipos del dominio: " + String.join(", ", qualified) + ".")
                        .withSubcode("DUPLICATE_SIMPLE_NAME")
                        .withEvidence(Map.of("name", name, "classes", qualified))
                        .requiring("Darle a cada concepto un nombre propio que diga en qué se diferencia; si son el mismo"
                                + " concepto, unificarlos. Pedir revisión humana con escalate si hace falta mover una clase.")
                        .notValid("usar nombres calificados en los argumentos", "agregar un número o una letra al nombre")
                        .suggesting("escalate", name, "Renombrar o unificar los tipos repetidos.")));
            }
        });
        return violations;
    }
}
