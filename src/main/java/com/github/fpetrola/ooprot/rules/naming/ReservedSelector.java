package com.github.fpetrola.ooprot.rules.naming;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Severity;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code RESERVED_SELECTOR}: ningún método del dominio (de cualquier visibilidad, también en roles y en
 * tipos anidados) usa un prefijo reservado como primera palabra de su selector en camelCase
 * ({@code get}, {@code set}, {@code is}, y en español {@code obtener}, {@code establecer}: léxico
 * configurable) ni un selector reservado ({@code equals}, {@code hashCode}, {@code toString}). La
 * igualdad por valor ({@code equals(Object)} y {@code hashCode()}) es legítima en un value object; su
 * {@code toString} no (un objeto se representa a sí mismo con un mensaje del negocio). Determinística.
 *
 * <p><b>Evasión más barata</b> (E-004, abierta): el mismo getter con otro verbo o sin verbo
 * ({@code darTotal()}, {@code total()} que devuelve el campo). La bloquea {@code DISGUISED_ACCESSOR}
 * (Fase 8), que reconoce el accesor por la forma (D-036), no por el nombre.
 */
public final class ReservedSelector implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("RESERVED_SELECTOR"),
            "Ningún método usa un selector reservado: get/set/is (y obtener/establecer) como prefijo, ni equals, hashCode"
                    + " o toString escritos a mano (la igualdad de un value object es la excepción).",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-004: el mismo getter con otro verbo o sin verbo (darTotal, total); lo bloquea DISGUISED_ACCESSOR en la Fase 8.");

    private static final List<String> VALUE_EQUALITY = List.of("equals/1", "hashCode/0");

    private final Lexicon reservedPrefixes;
    private final List<String> reservedNames;

    public ReservedSelector(RuleSettings settings) {
        this.reservedPrefixes = new Lexicon(settings.reservedSelectorPrefixes());
        this.reservedNames = settings.reservedSelectorNames();
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            String prefix = declared == type.declaration() ? "" : declared.getNameAsString() + ".";
            boolean valueObject = new DeclaredStereotype(declared).stereotype() == Stereotype.VALUE_OBJECT;
            for (MethodDeclaration method : declared.getMethods()) {
                violationOf(type, method, prefix, valueObject).ifPresent(violations::add);
            }
        }
        return violations;
    }

    private Optional<Violation> violationOf(InspectedType type, MethodDeclaration method, String prefix, boolean valueObject) {
        String selector = method.getNameAsString();
        String signature = selector + "/" + method.getParameters().size();
        if (reservedNames.contains(selector) && !(valueObject && VALUE_EQUALITY.contains(signature))) {
            return Optional.of(reserved(type, prefix + signature, selector, "RESERVED_NAME",
                    "El selector '" + selector + "' está reservado: "
                            + (valueObject ? "un value object se representa con un mensaje del negocio."
                                    : "solo un value object define su igualdad, y nadie escribe toString a mano.")));
        }
        return reservedPrefixes.firstWordOf(selector).map(word -> reserved(type, prefix + signature, selector, "RESERVED_PREFIX",
                "El selector '" + selector + "' empieza con '" + word + "': es un accesor (pedirle un dato al objeto o"
                        + " cambiárselo), no un mensaje del negocio."));
    }

    private static Violation reserved(InspectedType type, String member, String selector, String subcode, String reason) {
        return type.violation(DESCRIPTION, reason)
                .withSubcode(subcode).inMember(member)
                .withEvidence(Map.of("member", member, "selector", selector))
                .requiring("Decirle al objeto qué hacer en lugar de pedirle sus datos: definir el mensaje del negocio que"
                        + " usa ese dato en la clase que lo tiene (defineMessage) y mover allí la lógica del emisor.")
                .notValid("renombrar el getter con otro verbo (dar, traer, devolver) o sin verbo",
                        "devolver el campo envuelto o una copia", "hacer público el campo")
                .suggesting("defineMessage", type.toString(), "Tell, Don't Ask: el objeto hace el trabajo con su dato.");
    }
}
