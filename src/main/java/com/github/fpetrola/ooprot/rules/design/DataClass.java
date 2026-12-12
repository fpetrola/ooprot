package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.metrics.ClassMetrics;
import com.github.fpetrola.ooprot.metrics.DataClassStrategy;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;

/**
 * {@code DATA_CLASS} (Fase 4): un concepto del dominio que solo guarda y expone datos. Estrategia de Lanza
 * y Marinescu sobre la interfaz efectiva (todo lo no privado, E-045; los métodos que solo devuelven
 * constantes no son comportamiento, E-046), con los umbrales de {@code rules.dataClass} (D-061, D-063). Los
 * value objects no se juzgan acá (los cubre {@code EMPTY_VALUE_OBJECT}). Además, con subcódigo
 * {@code PUBLIC_FIELD}, un campo de instancia no privado en un concepto o value object de clase es un dato
 * expuesto a todo el paquete (E-065; determinístico).
 *
 * <p><b>Evasión más barata</b> (E-046 en parte, E-007): métodos triviales que usan un dato sin ser accesores
 * ({@code tieneNombre()}); los cubrirá {@code DATA_BAG} (Fase 8).
 */
public final class DataClass implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("DATA_CLASS"),
            "Un concepto tiene comportamiento: no solo guarda y expone datos (WOC y NOPA + NOAM de Lanza y Marinescu),"
                    + " y ninguna clase expone campos de instancia.",
            Scope.CLASS, Severity.ERROR, RuleKind.HEURISTIC,
            "E-046/E-007: agregar métodos triviales que usan un dato sin ser accesores (tieneNombre()); los cubrirá"
                    + " DATA_BAG en la Fase 8.");

    private final DataClassStrategy strategy;

    public DataClass(RuleSettings settings) {
        this.strategy = new DataClassStrategy(settings.dataClassWeightBelow(), settings.dataClassFewPublicData(),
                settings.dataClassManyPublicData(), settings.dataClassHighComplexity(),
                settings.dataClassVeryHighComplexity());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        Stereotype stereotype = type.stereotype();
        if (stereotype == Stereotype.ROLE) {
            return List.of();
        }
        ClassMetrics metrics = type.metrics();
        List<Violation> violations = new ArrayList<>();
        if (stereotype == Stereotype.CONCEPT && metrics.isDataClassBy(strategy)) {
            violations.add(type.violation(DESCRIPTION, "El concepto solo guarda y expone datos: casi toda su interfaz"
                            + " son accesores o campos, y el comportamiento que los usa está en otras clases.",
                            withClass(type, metrics.exposureEvidence()))
                    .requiring("Mover a este concepto el comportamiento que hoy hacen quienes leen sus datos"
                            + " (defineMessage sobre él con ese cálculo) y dejar de exponerlos.")
                    .notValid("agregar métodos que devuelven constantes o que solo preguntan por un dato",
                            "sacarles el public a los accesores", "convertirlo en un record")
                    .suggesting("defineMessage", type.toString(), "El comportamiento va donde están los datos."));
        }
        List<String> exposed = metrics.exposedFields();
        if (!exposed.isEmpty()) {
            violations.add(type.violation(DESCRIPTION, "Expone campos de instancia al paquete: " + String.join(", ", exposed)
                            + ".", withClass(type, Map.of("publicFields", exposed)))
                    .withSubcode("PUBLIC_FIELD").inMember(exposed.getFirst())
                    .requiring("Declarar los campos private; quien los leía tiene que pedirle a la clase lo que necesita"
                            + " (defineMessage).")
                    .notValid("reemplazar el campo por un accesor")
                    .suggesting("defineMessage", type.toString(), "Los datos son privados; se piden con mensajes."));
        }
        return violations;
    }

    private Map<String, Object> withClass(InspectedType type, Map<String, Object> evidence) {
        Map<String, Object> item = new java.util.LinkedHashMap<>();
        item.put("class", type.toString());
        item.putAll(evidence);
        return item;
    }
}
