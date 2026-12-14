package com.github.fpetrola.ooprot.rules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import java.util.Set;
import java.util.EnumSet;

/**
 * Una pieza de código de una clase del dominio: el cuerpo de un método o constructor, un bloque de
 * inicialización o el inicializador de un campo, con el miembro al que pertenece ({@code total/0},
 * {@code <init>/1}, {@code precios}, {@code Interna.medir/1}) y el tipo que lo declara (el principal o
 * uno anidado). Las reglas de cuerpo recorren todos sus nodos, también los de lambdas y clases anónimas
 * o locales.
 */
public final class CodeBody {

    private static final Set<String> COMPARING_CALLS = Set.of("equals", "getClass", "compare",
            "compareTo", "equalsIgnoreCase", "deepEquals", "hashCode");
    private static final Set<UnaryExpr.Operator> INCREMENTS = EnumSet.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT, UnaryExpr.Operator.POSTFIX_DECREMENT);

    private final InspectedType type;
    private final TypeDeclaration<?> owner;
    private final Optional<MethodDeclaration> method;
    private final String member;
    private final Node root;

    CodeBody(InspectedType type, TypeDeclaration<?> owner, Optional<MethodDeclaration> method, String member, Node root) {
        this.type = type;
        this.owner = owner;
        this.method = method;
        this.member = member;
        this.root = root;
    }

    /** El tipo que declara este código (el principal o uno anidado). */
    public TypeDeclaration<?> owner() {
        return owner;
    }

    /** El miembro al que pertenece ({@code total/0}, {@code <init>/1}, {@code precios}). */
    public String member() {
        return member;
    }

    /** El nodo raíz y todos sus descendientes, en orden de recorrido. */
    public List<Node> nodes() {
        List<Node> nodes = new ArrayList<>(List.of(root));
        collect(root, nodes);
        return nodes;
    }

    /**
     * Si es el cuerpo de {@code equals(Object)} de un value object que solo compara (E-058): sin
     * asignaciones, incrementos ni creaciones, y sin más mensajes que los de comparar ({@code equals},
     * {@code getClass}, {@code compare}...). Es el protocolo de igualdad, que pregunta por el tipo del otro.
     */
    public boolean isValueEquality() {
        return new DeclaredStereotype(owner).stereotype() == Stereotype.VALUE_OBJECT
                && method.filter(declared -> declared.getNameAsString().equals("equals")
                        && declared.getParameters().size() == 1
                        && declared.getParameter(0).getType().asString().matches("(java\\.lang\\.)?Object")).isPresent()
                && onlyCompares();
    }

    /** Si la pregunta de tipo es por el propio tipo del value object, dentro de su {@code equals(Object)}. */
    public boolean isValueEqualityAbout(Type questioned) {
        String written = questioned instanceof ClassOrInterfaceType named ? named.getNameAsString() : questioned.asString();
        return isValueEquality() && written.equals(owner.getNameAsString());
    }

    private boolean onlyCompares() {
        for (Node node : nodes()) {
            if (node instanceof AssignExpr || node instanceof ObjectCreationExpr || node instanceof LambdaExpr
                    || node instanceof UnaryExpr unary && INCREMENTS.contains(unary.getOperator())
                    || node instanceof MethodCallExpr call && !COMPARING_CALLS.contains(call.getNameAsString())) {
                return false;
            }
        }
        return true;
    }

    /** Una violación de la regla en un nodo de este código: clase, miembro, línea y expresión como evidencia. */
    public Violation violationAt(RuleDescription rule, Node node, String reason) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", type.toString());
        evidence.put("member", member);
        evidence.put("line", node.getBegin().map(position -> position.line).orElse(0));
        evidence.put("expression", firstLine(node));
        return rule.violation(type.toString(), reason).inMember(member).withEvidence(evidence);
    }

    /** Resuelve con el symbol solver; si no puede, falla cerrado (D-042). */
    public <T> T resolved(Node node, Supplier<T> resolution) {
        return type.resolved(node, resolution);
    }

    /** Resuelve algo que no sale de un nodo puntual (la declaración de un tipo ya resuelto); falla cerrado en este código. */
    public <T> T resolved(Supplier<T> resolution) {
        return type.resolved(root, resolution);
    }

    @Override
    public String toString() {
        return type + "#" + member;
    }

    private static void collect(Node parent, List<Node> nodes) {
        for (Node child : parent.getChildNodes()) {
            nodes.add(child);
            collect(child, nodes);
        }
    }

    private static String firstLine(Node node) {
        String text = node.toString();
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end) + " ...";
    }
}
