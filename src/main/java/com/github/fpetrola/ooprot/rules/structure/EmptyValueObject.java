package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code EMPTY_VALUE_OBJECT}: un value object (record, o clase inmutable con igualdad por valor; también
 * los anidados) tiene al menos una operación real. No lo son, por la forma y no por el nombre: un accesor
 * (D-036), el protocolo de igualdad ({@code equals}, {@code hashCode}, {@code toString}, {@code compareTo}),
 * una comparación con otro objeto del mismo tipo ({@code esIgualA}, {@code esMayorQue}: un parámetro del
 * tipo y un {@code return} que solo compara) ni la conversión de un campo a texto ({@code comoTexto}). Las
 * fábricas estáticas y los accesores implícitos de un record no son operaciones. Un enum no se juzga acá
 * (un enum usado como código de tipo es de {@code TYPE_DISPATCH}, Fase 8). Determinística.
 *
 * <p>Desde la Fase 7 (D-124) tampoco lo son la comparación por igualdad de campos con parámetros ({@code tieneIsbn},
 * E-092) ni el dato derivado trivial de un campo ({@code longitud()} con {@code codigo.length()}, E-023).
 *
 * <p><b>Evasión más barata</b> (E-128, abierta): una operación de formato ({@code esValido()} con {@code matches}) o un
 * cálculo de relleno con los campos. Por la forma es la de {@code Patente} (L-008); si el valor se usa como id, lo ven
 * {@code DISGUISED_IDENTITY} e {@code INTERNAL_LOOKUP_AS_COLLABORATION}.
 */
public final class EmptyValueObject implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("EMPTY_VALUE_OBJECT"),
            "Un value object tiene al menos una operación que no es accesor, igualdad, comparación ni conversión a texto.",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-023: cerrada en la Fase 7 (dato derivado y comparación con un parámetro, D-124); queda una operación de"
                    + " formato (esValido) o un cálculo de relleno, E-128, que por la forma es la de una Patente.");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            if (!declared.isEnumDeclaration() && new DeclaredStereotype(declared).stereotype() == Stereotype.VALUE_OBJECT) {
                emptiness(type, declared).ifPresent(violations::add);
            }
        }
        return violations;
    }

    private Optional<Violation> emptiness(InspectedType type, TypeDeclaration<?> declared) {
        Map<String, Object> trivial = new LinkedHashMap<>();
        for (MethodDeclaration method : declared.getMethods()) {
            TrivialOperation operation = new TrivialOperation(declared, method);
            if (operation.isOperation()) {
                Optional<String> kind = operation.kind();
                if (kind.isEmpty()) {
                    return Optional.empty();
                }
                trivial.put(operation.signature(), kind.get());
            }
        }
        String name = declared.getNameAsString();
        return Optional.of(type.violation(DESCRIPTION, "El value object '" + name + "' no tiene ninguna operación real"
                        + (trivial.isEmpty() ? "" : ": " + String.join(", ", trivial.keySet())
                                + " solo devuelven, comparan o convierten sus datos") + ".")
                .withSubcode("NO_REAL_OPERATION").inMember(type.isMain(declared) ? "" : name)
                .withEvidence(Map.of("valueObject", name, "trivialOperations", trivial))
                .requiring("Darle al value object la operación del negocio que hoy hace quien lo usa (defineMessage sobre"
                        + " el value object), o colaborar por referencia con el concepto que representa (addCollaborator).")
                .notValid("agregar una operación trivial (esIgualA, comoTexto, devolver una parte del dato)",
                        "agregar un accesor con otro nombre", "convertirlo en un concepto mutable")
                .suggesting("defineMessage", name, "La operación que calcula con el dato vive en el value object."));
    }
}
