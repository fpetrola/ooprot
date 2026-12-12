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
import com.github.fpetrola.ooprot.rules.Severity;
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
 * <p><b>Evasión más barata</b> (E-023, abierta): una operación trivial que no compara ni devuelve el campo
 * tal cual ({@code escala()} que devuelve {@code monto.scale()}, {@code longitud()}). La refina la
 * clasificación de fichas opacas ({@code OpaqueToken}) de {@code DISGUISED_IDENTITY} (Fase 7).
 */
public final class EmptyValueObject implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("EMPTY_VALUE_OBJECT"),
            "Un value object tiene al menos una operación que no es accesor, igualdad, comparación ni conversión a texto.",
            Scope.CLASS, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-023: una operación trivial que no compara ni devuelve el campo (escala, longitud); la refina la"
                    + " clasificación de fichas opacas de DISGUISED_IDENTITY en la Fase 7.");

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
                .withSubcode("NO_REAL_OPERATION").inMember(declared == type.declaration() ? "" : name)
                .withEvidence(Map.of("valueObject", name, "trivialOperations", trivial))
                .requiring("Darle al value object la operación del negocio que hoy hace quien lo usa (defineMessage sobre"
                        + " el value object), o colaborar por referencia con el concepto que representa (addCollaborator).")
                .notValid("agregar una operación trivial (esIgualA, comoTexto, devolver una parte del dato)",
                        "agregar un accesor con otro nombre", "convertirlo en un concepto mutable")
                .suggesting("defineMessage", name, "La operación que calcula con el dato vive en el value object."));
    }
}
