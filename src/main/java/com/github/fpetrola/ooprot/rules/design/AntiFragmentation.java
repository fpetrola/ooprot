package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code ANTI_FRAGMENTATION} (Fase 4): la complejidad no se reparte para bajar las métricas.
 * <ul>
 * <li>{@code TRIVIAL_PRIVATE_METHODS}: más de {@code rules.antiFragmentation.maxTrivialPrivateMethods} (2)
 *     métodos privados de una sentencia usados desde un solo lugar (E-013). Pide revisión humana y no
 *     bloquea (D-071, provisoria): un Composed Method legítimo tiene la misma forma y rellenar evade (E-078);</li>
 * <li>{@code STATELESS_CONCEPT}: un concepto sin estado (sin campos de instancia), sin rol ni superclase, con
 *     un mensaje que recibe solo valores sueltos (primitivos o tipos del JDK, ningún objeto del dominio): la
 *     "clase sin estado que recibe todo" con la que se esquiva la envidia. Un concepto sin estado que le manda
 *     mensajes a objetos del dominio que recibe (un coordinador) no se juzga acá; tampoco un concepto vacío
 *     recién creado (lo juzga {@code validateSession}, Fase 5) ni una variante sin estado que cumple un rol
 *     (polimorfismo). Los parámetros que el cuerpo no nombra y los campos que ningún método lee no
 *     cuentan (E-077);</li>
 * <li>{@code STATELESS_COORDINATOR}: un concepto sin estado que les manda mensajes a dos o más objetos del
 *     dominio que recibe (un Service renombrado o un coordinador legítimo): revisión humana, no bloquea
 *     (D-072).</li>
 * </ul>
 * Heurística: {@code STATELESS_CONCEPT} bloquea; las otras dos viajan en {@code signals[]}.
 *
 * <p><b>Evasión más barata</b> (E-013, abierta en parte): privados de dos sentencias, o reusados
 * artificialmente desde dos lugares.
 */
public final class AntiFragmentation implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("ANTI_FRAGMENTATION"),
            "La complejidad no se reparte en métodos privados de una línea ni en conceptos sin estado que reciben todo"
                    + " por parámetro.",
            Scope.CLASS, Severity.ERROR, RuleKind.HEURISTIC,
            "E-013: privados de dos sentencias o reusados artificialmente desde dos lugares; queda abierta en parte.");

    private final int maxTrivialPrivateMethods;

    public AntiFragmentation(RuleSettings settings) {
        this.maxTrivialPrivateMethods = settings.antiFragmentationMaxTrivialPrivateMethods();
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            List<String> trivial = new TrivialPrivateMethods(declared).selectors();
            if (trivial.size() > maxTrivialPrivateMethods) {
                violations.add(type.violation(DESCRIPTION, declared.getNameAsString() + " reparte su lógica en "
                                + trivial.size() + " métodos privados de una línea usados una sola vez: "
                                + String.join(", ", trivial) + ".")
                        .withSubcode("TRIVIAL_PRIVATE_METHODS")
                        .withEvidence(Map.of("type", declared.getNameAsString(), "trivialPrivateMethods", trivial,
                                "max", maxTrivialPrivateMethods))
                        .requiring("Escribir el cálculo en el mensaje que lo usa, o llevar cada paso al objeto dueño de"
                                + " los datos que toca (defineMessage sobre ese objeto).")
                        .notValid("partir el método en privados triviales", "llamar a cada privado desde dos lugares")
                        .suggesting("defineMessage", declared.getNameAsString(), "Un paso con nombre vive en su dueño.")
                        .withSeverity(Severity.HUMAN_REVIEW));
            }
            if (new StatelessConcept(type, declared).isCalculator()) {
                violations.add(type.violation(DESCRIPTION, declared.getNameAsString() + " no tiene estado: sus mensajes"
                                + " reciben todo por parámetro y trabajan con datos de otros.")
                        .withSubcode("STATELESS_CONCEPT")
                        .withEvidence(Map.of("type", declared.getNameAsString(), "methods", declared.getMethods().size()))
                        .requiring("Llevar cada mensaje al objeto dueño de los datos que usa (defineMessage), o darle al"
                                + " concepto los colaboradores con los que trabaja (addCollaborator).")
                        .notValid("crear otra clase sin estado", "pasar los datos como parámetros sueltos")
                        .suggesting("addCollaborator", declared.getNameAsString(), "Un concepto conoce a sus colaboradores."));
            } else if (new StatelessConcept(type, declared).isCoordinatorOfSeveral()) {
                violations.add(type.violation(DESCRIPTION, declared.getNameAsString() + " no tiene estado y junta los"
                                + " datos de varios objetos del dominio que recibe: puede ser un Service renombrado.")
                        .withSubcode("STATELESS_COORDINATOR")
                        .withEvidence(Map.of("type", declared.getNameAsString()))
                        .requiring("Revisión humana: si coordina, dejarlo; si calcula con datos ajenos, llevar el cálculo al"
                                + " objeto dueño de los datos (defineMessage) o darle al concepto sus colaboradores"
                                + " (addCollaborator).")
                        .notValid("agregar un campo que no se usa", "agregar un parámetro de adorno")
                        .suggesting("defineMessage", declared.getNameAsString(), "Cada dato lo trabaja su dueño.")
                        .withSeverity(Severity.HUMAN_REVIEW));
            }
        }
        return violations;
    }
}
