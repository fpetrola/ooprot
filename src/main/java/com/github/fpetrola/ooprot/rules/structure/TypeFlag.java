package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;

/**
 * {@code TYPE_FLAG}: una clase que cumple un rol contesta uno de sus mensajes sin parámetros con una constante
 * ({@code esTarjeta() { return true; }}, E-107). Es una bandera para que el cliente pregunte el tipo y decida afuera.
 * Determinística, con las constantes disfrazadas plegadas por {@link ConstantAnswer} (E-112).
 *
 * <p>Severidad {@code human_review} (D-104, decisión provisoria del coordinador, pendiente del usuario): la misma forma
 * es honesta en un predicado de estado ({@code admiteCambios() { return false; }} en un estado terminal); si es
 * bandera o predicado lo decide una persona. El despacho del lado del consumidor ({@code if (medio.esTarjeta())}) lo
 * ataca {@code TYPE_DISPATCH} (Fase 8).
 *
 * <p>Mira los métodos de instancia sin parámetros, que no devuelven {@code void}, con {@code @Override}, en una clase
 * que implementa algún tipo (los que agrega {@code addImplementor} llevan {@code @Override}); quedan afuera
 * {@code hashCode} y {@code toString}.
 */
public final class TypeFlag implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("TYPE_FLAG"),
            "Un implementador no contesta un mensaje de su rol sin parámetros con una constante: sería una bandera para"
                    + " preguntarle el tipo.",
            Scope.CLASS, Severity.HUMAN_REVIEW, RuleKind.DETERMINISTIC,
            "E-112: una constante que no se pliega (una lambda, List.of().isEmpty()) o un cálculo con el estado que siempre"
                    + " da lo mismo (E-107); el despacho del consumidor, TYPE_DISPATCH en la Fase 8.");

    private static final Set<String> OBJECT_PROTOCOL = Set.of("hashCode", "toString");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            if (!implementsSomething(declared)) {
                continue;
            }
            ConstantAnswer answers = new ConstantAnswer(declared);
            for (MethodDeclaration method : declared.getMethods()) {
                if (isCandidate(method) && answers.answersAConstant(method)) {
                    violations.add(flag(type, declared, method));
                }
            }
        }
        return violations;
    }

    private static boolean implementsSomething(TypeDeclaration<?> declared) {
        boolean isInterface = declared instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
        return !isInterface && declared instanceof NodeWithImplements<?> implementing
                && !implementing.getImplementedTypes().isEmpty();
    }

    private static boolean isCandidate(MethodDeclaration method) {
        return !method.isStatic() && method.getParameters().isEmpty() && !method.getType().isVoidType()
                && method.getAnnotationByName("Override").isPresent()
                && !OBJECT_PROTOCOL.contains(method.getNameAsString());
    }

    private static Violation flag(InspectedType type, TypeDeclaration<?> declared, MethodDeclaration method) {
        String selector = method.getNameAsString();
        String owner = declared.getNameAsString();
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("member", selector + "/0");
        evidence.put("answer", method.getBody().map(Object::toString).orElse(""));
        return type.violation(DESCRIPTION, "El mensaje '" + selector + "' de " + owner + " no recibe nada y se contesta"
                        + " siempre con la misma constante: si quien lo envía decide con la respuesta, es una bandera para"
                        + " preguntarle a " + owner + " qué clase de objeto es.")
                .withSubcode("CONSTANT_ANSWER").inMember(selector + "/0")
                .withEvidence(evidence)
                .requiring("Revisar quién envía '" + selector + "' y para qué. Si decide qué hacer según la respuesta"
                        + " (tell, don't ask), pedirle al rol ese comportamiento y que cada implementador lo haga a su"
                        + " manera. Si es un predicado de estado (admiteCambios() que un estado terminal contesta con"
                        + " false), puede ser legítimo: que lo confirme una persona.")
                .notValid("esconder la constante en un cast, una local, un método privado o una comparación consigo"
                        + " mismo", "contestar con un cálculo que siempre da lo mismo")
                .suggesting("defineRole", owner, "Que el rol pida el comportamiento que hoy decide el que pregunta.");
    }
}
