package com.github.fpetrola.ooprot.rules.session;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code INCOMPLETE_CONCEPT} (subcódigo de {@code PRECONDITION_FAILED}, plan §5.6): al cerrar la sesión, cada
 * concepto tocado tiene al menos un mensaje público de instancia. Un concepto sin mensajes es un portador de
 * datos o un nombre sin responsabilidad. Los constructores, las fábricas estáticas y los métodos privados no son
 * mensajes. No juzga value objects, roles, records ni enums. Determinística.
 *
 * <p>No es parte del perfil que corre en cada escritura: durante la sesión, un concepto recién creado con
 * {@code defineConcept} puede no tener mensajes todavía. Solo la evalúa {@code validateSession}.
 *
 * <p><b>Evasión más barata</b> (E-086, abierta): un mensaje público que no hace nada con el estado
 * ({@code public boolean listo() { return true; }}) para cerrar la sesión.
 */
public final class IncompleteConcept implements ClassRule {

    private static final String SUBCODE = "INCOMPLETE_CONCEPT";
    private static final RuleDescription DESCRIPTION = new RuleDescription(RuleId.PRECONDITION_FAILED,
            "Al cerrar la sesión, cada concepto tocado tiene al menos un mensaje público de instancia (INCOMPLETE_CONCEPT).",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-086: un mensaje público que no hace nada con el estado (return true) solo para cerrar la sesión; lo"
                    + " persiguen STATELESS_CONCEPT y las reglas de forma procedural de la Fase 8.");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        TypeDeclaration<?> main = type.declaredTypes().stream().filter(type::isMain).findFirst().orElseThrow();
        if (type.stereotype() != Stereotype.CONCEPT || main.isEnumDeclaration() || main.isRecordDeclaration()
                || hasPublicMessage(main)) {
            return List.of();
        }
        String name = main.getNameAsString();
        return List.of(type.violation(DESCRIPTION, "El concepto '" + name
                        + "' no tiene ningún mensaje público: no se le puede pedir nada.")
                .withSubcode(SUBCODE)
                .withEvidence(Map.of("concept", name, "publicMessages", 0))
                .requiring("Darle a " + name + " el comportamiento de su responsabilidad con defineMessage(" + name
                        + ", ...) y volver a validar la sesión; si el concepto sobra, pedir revisión humana con escalate.")
                .notValid("agregar un mensaje que no hace nada con el estado (return true, un método vacío)",
                        "agregar un getter o un setter con otro nombre", "convertirlo en un value object sin operaciones")
                .suggesting("defineMessage", name, "El concepto existe para responder mensajes de su responsabilidad."));
    }

    private static boolean hasPublicMessage(TypeDeclaration<?> type) {
        return type.getMethods().stream().anyMatch(method -> method.isPublic() && !method.isStatic());
    }
}
