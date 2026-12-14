package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;

/**
 * {@code PRIMITIVE_RECOGNITION} (D-152): un texto usado para reconocer algo del dominio. Determinística, {@code error}.
 * Dos hallazgos:
 * <ul>
 * <li>{@code FIELD_COMPARED}: en un value object con más de un campo, un campo {@code String} comparado
 *     ({@code equals}, {@code equalsIgnoreCase}, {@code compareTo}, {@code contentEquals}, {@code Objects.equals},
 *     {@code ==}), tal cual o normalizado ({@code trim}, {@code toLowerCase}, {@code Normalizer}, un método propio de
 *     texto a texto), contra un parámetro de texto del mensaje o contra el mismo campo de otra instancia
 *     ({@code Parada.estaEn(String)}).</li>
 * <li>{@code PARAMETER_COMPARED}: un parámetro {@code String} de un mensaje del dominio que se pasa tal cual a un
 *     mensaje cuyo parámetro termina comparado contra un campo (transitivo: {@code Recorrido.indiceDe(String)} y
 *     quien le pasa su texto).</li>
 * </ul>
 * No son hallazgo, por la forma: el value object cuyo único campo es el texto (es el que encierra la regla de
 * reconocimiento: {@code Ciudad}, {@code Isbn}, {@code Email}); el protocolo ({@code equals}, {@code hashCode},
 * {@code toString}, {@code compareTo}); la comparación contra un literal o una constante (es de {@code TYPE_DISPATCH});
 * los métodos estáticos (las fábricas que leen texto de borde, D-143); el texto que solo se muestra; los conceptos
 * (un campo de texto en un concepto ya lo rechaza {@code PRIMITIVE_COLLABORATOR}).
 *
 * <p><b>Evasión más barata</b> (E-165, E-166): comparar por otra vía ({@code startsWith}, {@code matches}, un
 * {@code Set} o un mapa de textos), o pasar el texto por una local antes de compararlo.
 */
public final class PrimitiveRecognition implements ModelRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("PRIMITIVE_RECOGNITION"),
            "Un texto no se usa para reconocer algo del dominio: la regla de reconocimiento vive en un value object.",
            Scope.MODEL, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-165: comparar con startsWith, matches o un Set de textos; E-166: pasar el texto por una local antes de"
                    + " compararlo.");

    private static final Set<String> PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0", "compareTo/1");

    /** Un parámetro de un mensaje cuyo texto termina comparado contra un campo. */
    private record Position(String type, String selector, int arity, int index) {
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        List<Violation> violations = new ArrayList<>();
        Set<Position> positions = new LinkedHashSet<>();
        for (InspectedType file : model) {
            for (TypeDeclaration<?> type : file.declaredTypes()) {
                if (!type.isEnumDeclaration() && new DeclaredStereotype(type).stereotype() == Stereotype.VALUE_OBJECT) {
                    fieldComparisons(file, type, positions, violations);
                }
            }
        }
        Set<String> reported = new LinkedHashSet<>();
        boolean grew = !positions.isEmpty();
        while (grew) {
            grew = false;
            for (InspectedType file : model) {
                for (TypeDeclaration<?> type : file.declaredTypes()) {
                    for (MethodDeclaration method : type.getMethods()) {
                        Optional<Position> found = passedParameter(file, type, method, positions);
                        if (found.isPresent() && positions.add(found.get())) {
                            grew = true;
                            String member = memberOf(file, type, method);
                            if (reported.add(qualified(type) + "#" + member)) {
                                violations.add(parameterCompared(file, type, method, member));
                            }
                        }
                    }
                }
            }
        }
        return violations;
    }

    private void fieldComparisons(InspectedType file, TypeDeclaration<?> type, Set<Position> positions,
            List<Violation> violations) {
        Set<String> textFields = TextComparison.textFields(type);
        if (textFields.isEmpty() || TextComparison.instanceFieldCount(type) == 1) {
            return;
        }
        for (MethodDeclaration method : type.getMethods()) {
            if (method.isStatic() || method.getBody().isEmpty() || PROTOCOL.contains(signature(method))) {
                continue;
            }
            List<TextComparison> comparisons = TextComparison.in(type, method, textFields);
            if (comparisons.isEmpty()) {
                continue;
            }
            comparisons.forEach(comparison -> comparison.parameterIndex().ifPresent(index ->
                    positions.add(new Position(qualified(type), method.getNameAsString(), method.getParameters().size(),
                            index))));
            TextComparison first = comparisons.getFirst();
            Map<String, Object> evidence = new LinkedHashMap<>();
            evidence.put("member", memberOf(file, type, method));
            evidence.put("field", first.field());
            evidence.put("expression", first.expression());
            evidence.put("comparedWith", first.other());
            violations.add(file.violation(DESCRIPTION, "El value object '" + type.getNameAsString() + "' reconoce con su"
                            + " texto '" + first.field() + "' en " + method.getNameAsString() + " (" + first.expression()
                            + "): la regla de reconocimiento (mayúsculas, tildes, espacios) queda repartida en quien"
                            + " compara textos.")
                    .withSubcode("FIELD_COMPARED").inMember(memberOf(file, type, method))
                    .withEvidence(evidence)
                    .requiring("Crear un value object que encierre la regla de reconocimiento, con el texto como único"
                            + " campo (por ejemplo " + suggestedName(first.field()) + " con su normalización y"
                            + " reconoce(String)/esLaMisma(" + suggestedName(first.field()) + ")), con defineValueObject, y"
                            + " usarlo como tipo del campo '" + first.field() + "' en lugar del texto. Si "
                            + type.getNameAsString() + " ya estaba en el dominio: replacePrimitiveWithObject con class "
                            + type.getNameAsString() + ", field " + first.field() + ", valueObjectName y operatorMapping"
                            + " (por ejemplo {\"" + first.operator() + "\": \"esLaMisma\"}).")
                    .notValid("mover la comparación a un método privado o a otra clase", "comparar con startsWith,"
                            + " matches o un Set de textos", "convertir el texto a un enum o a un número para compararlo")
                    .suggesting("replacePrimitiveWithObject", type.getNameAsString() + "." + first.field(),
                            "El texto pasa a un value object que lo reconoce."));
        }
    }

    private static String suggestedName(String field) {
        return Character.toUpperCase(field.charAt(0)) + field.substring(1);
    }

    /** El parámetro de texto del método que se pasa tal cual a una posición reconocida, si hay uno. */
    private static Optional<Position> passedParameter(InspectedType file, TypeDeclaration<?> type, MethodDeclaration method,
            Set<Position> positions) {
        if (method.getBody().isEmpty()) {
            return Optional.empty();
        }
        List<Parameter> parameters = method.getParameters();
        for (int index = 0; index < parameters.size(); index++) {
            Parameter parameter = parameters.get(index);
            if (!TextComparison.isText(parameter.getType())) {
                continue;
            }
            for (MethodCallExpr call : method.getBody().get().findAll(MethodCallExpr.class)) {
                for (int argument = 0; argument < call.getArguments().size(); argument++) {
                    if (!(call.getArgument(argument) instanceof NameExpr name)
                            || !name.getNameAsString().equals(parameter.getNameAsString())) {
                        continue;
                    }
                    int position = argument;
                    boolean candidate = positions.stream().anyMatch(known -> known.selector()
                            .equals(call.getNameAsString()) && known.arity() == call.getArguments().size()
                            && known.index() == position);
                    if (!candidate) {
                        continue;
                    }
                    ResolvedMethodDeclaration resolved = file.resolved(call, call::resolve);
                    Position target = new Position(resolved.declaringType().getQualifiedName(), resolved.getName(),
                            resolved.getNumberOfParams(), position);
                    if (positions.contains(target)) {
                        return Optional.of(new Position(qualified(type), method.getNameAsString(),
                                parameters.size(), index));
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static Violation parameterCompared(InspectedType file, TypeDeclaration<?> type, MethodDeclaration method,
            String member) {
        return file.violation(DESCRIPTION, "El mensaje " + type.getNameAsString() + "." + method.getNameAsString()
                        + " recibe un texto que termina comparado contra un campo de texto: quien lo envía tiene que decir"
                        + " qué reconoce, no un texto suelto.")
                .withSubcode("PARAMETER_COMPARED").inMember(member)
                .withEvidence(Map.of("member", member, "expression", method.getDeclarationAsString(false, false, true)))
                .requiring("El parámetro tiene que ser el value object que encierra la regla de reconocimiento, no el"
                        + " texto: replacePrimitiveWithObject sobre el campo comparado cambia el tipo de los parámetros de"
                        + " este mensaje y de sus emisores.")
                .notValid("agregar un mensaje paralelo con otro nombre que reciba el texto");
    }

    private static String memberOf(InspectedType file, TypeDeclaration<?> type, MethodDeclaration method) {
        return (file.isMain(type) ? "" : type.getNameAsString() + ".") + method.getNameAsString() + "/"
                + method.getParameters().size();
    }

    private static String signature(MethodDeclaration method) {
        return method.getNameAsString() + "/" + method.getParameters().size();
    }

    private static String qualified(TypeDeclaration<?> type) {
        return type.getFullyQualifiedName().orElse(type.getNameAsString());
    }
}
