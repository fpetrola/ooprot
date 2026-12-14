package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Comparison;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Hole;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.HoleKind;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;

/**
 * {@code PER_FIELD_MESSAGES} (D-164, tramo 12e, E-172): el lado del receptor de los clones. Dos o más mensajes de una
 * clase cuyos nombres difieren en un solo segmento camelCase que nombra un campo propio, y cuyos cuerpos son iguales salvo
 * ese campo ({@code Z80.loadAImmediate} / {@code loadBImmediate}: {@code a = fetch();} / {@code b = fetch();}). Señal
 * ({@code warning}, P-37 (a)). Un nombre de un solo segmento (el del campo: {@code peso()}, {@code alto()}) no cuenta:
 * es un mensaje sobre ese campo, no un mensaje repetido por campo. Su salida (unificar en {@code loadImmediate(Register)}) es manual.
 *
 * <p><b>Evasión más barata</b>: que el cuerpo difiera en algo más que el campo (una sentencia de adorno), o nombres que
 * difieren en más de un segmento.
 */
public final class PerFieldMessages implements ClassRule {

    public static final RuleId ID = new RuleId("PER_FIELD_MESSAGES");

    private static final RuleDescription DESCRIPTION = new RuleDescription(ID,
            "Una clase no repite un mensaje por cada campo: el campo es un dato del mensaje.",
            Scope.CLASS, Severity.WARNING, RuleKind.DETERMINISTIC,
            "Que el cuerpo difiera en algo más que el campo, o que los nombres difieran en más de un segmento.");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        TypeDeclaration<?> declaration = type.declaredTypes().getFirst();
        if (!(declaration instanceof ClassOrInterfaceDeclaration concrete) || concrete.isInterface()) {
            return List.of();
        }
        Set<String> fields = CloneNormalizer.memberNames(declaration);
        CloneNormalizer normalizer = new CloneNormalizer(List.of(declaration));
        List<MethodDeclaration> methods = declaration.getMethods().stream()
                .filter(method -> method.getBody().isPresent() && !method.isStatic()).toList();
        List<Violation> violations = new ArrayList<>();
        Set<String> reported = new LinkedHashSet<>();
        for (int i = 0; i < methods.size(); i++) {
            MethodDeclaration first = methods.get(i);
            if (reported.contains(first.getNameAsString())) {
                continue;
            }
            List<String> family = new ArrayList<>(List.of(first.getNameAsString()));
            for (int j = i + 1; j < methods.size(); j++) {
                MethodDeclaration other = methods.get(j);
                if (perField(normalizer, declaration, fields, first, other)) {
                    family.add(other.getNameAsString());
                }
            }
            if (family.size() >= 2) {
                reported.addAll(family);
                String member = first.getNameAsString() + "/" + first.getParameters().size();
                Map<String, Object> evidence = new LinkedHashMap<>();
                evidence.put("class", type.toString());
                evidence.put("member", member);
                evidence.put("messages", family);
                violations.add(type.violation(DESCRIPTION, "Los mensajes " + String.join(", ", family) + " de "
                                + declaration.getNameAsString() + " son iguales salvo el campo que nombran: el campo es un"
                                + " dato del mensaje, no parte de su nombre.", evidence)
                        .inMember(member)
                        .requiring("Definir un mensaje que reciba ese dato (por ejemplo loadImmediate(Register), con un"
                                + " value object o un rol para el campo), redefinir los emisores para usarlo"
                                + " (redefineMessage) y quitar los mensajes por campo (removeMethod).")
                        .notValid("agregar un mensaje más por campo"));
            }
        }
        return violations;
    }

    private static boolean perField(CloneNormalizer normalizer, TypeDeclaration<?> owner, Set<String> fields,
            MethodDeclaration left, MethodDeclaration right) {
        if (left.getParameters().size() != right.getParameters().size()) {
            return false;
        }
        int segment = CloneNormalizer.singleDifferingSegment(left.getNameAsString(), right.getNameAsString());
        if (segment < 0 || CloneNormalizer.segments(left.getNameAsString()).size() < 2) {
            return false;
        }
        String a = CloneNormalizer.segments(left.getNameAsString()).get(segment);
        String b = CloneNormalizer.segments(right.getNameAsString()).get(segment);
        if (!fields.contains(a.toLowerCase(Locale.ROOT)) || !fields.contains(b.toLowerCase(Locale.ROOT))) {
            return false;
        }
        Comparison comparison = normalizer.compareMessages(owner, left, right);
        return comparison.isClone() && !comparison.holes().isEmpty() && comparison.holes().stream()
                .allMatch(hole -> hole.kind() == HoleKind.COLLABORATOR && names(hole, a, b));
    }

    private static boolean names(Hole hole, String left, String right) {
        return fieldName(hole.leftValue()).equalsIgnoreCase(left) && fieldName(hole.rightValue()).equalsIgnoreCase(right);
    }

    private static String fieldName(String expression) {
        return expression.startsWith("this.") ? expression.substring("this.".length()) : expression;
    }
}
