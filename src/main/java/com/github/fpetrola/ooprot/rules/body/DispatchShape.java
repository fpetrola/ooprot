package com.github.fpetrola.ooprot.rules.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.WhileStmt;

/**
 * Para {@code TYPE_DISPATCH} (tramo 8a): las pruebas de un discriminador contra una constante en un código, con la
 * decisión a la que pertenece cada una. Una prueba es una igualdad ({@code ==}, {@code !=}, {@code equals},
 * {@code equalsIgnoreCase}, {@code Objects.equals}) entre una expresión y una constante, o la etiqueta de un
 * {@code case} de un {@code switch} de sentencia o de expresión. La decisión es la condición entera que la contiene (las
 * pruebas unidas con {@code &&}, {@code ||} o negadas son una sola decisión: {@code dia == SABADO || dia == DOMINGO}
 * pregunta si pertenece a un conjunto) o la entrada del {@code switch}. Cadenas de {@code if}, {@code if} sucesivos,
 * ternarios anidados y {@code switch} dan una decisión por caso.
 *
 * <p>Desde la revisión del tramo 8a (E-157), la decisión atraviesa también {@code & | ^} y la comparación con un literal
 * booleano ({@code == true}, {@code != false}); y es rama, además de la condición de un {@code if}, un ternario, un bucle
 * o una guarda, el cortocircuito cuyo otro lado tiene efectos ({@code bandera && lista.add(x)}) y el predicado de un
 * filtro ({@code Optional.filter(Rol::bandera)}).
 *
 * <p>Desde el tramo 12d (D-160), una máscara o un corrimiento con operandos constantes ({@code (op & 0xC0) == 0x40},
 * {@code switch ((op >> 3) & 7)}) es una prueba sobre {@code op}, con la máscara como parte de la constante; con la
 * máscara en un campo o un parámetro no es prueba de caso ({@link MaskedTest}).
 */
final class DispatchShape {

    /** Una prueba del discriminador {@code subject} contra la constante {@code constant}. */
    record Test(CodeBody body, Node node, Node decision, Expression subject, String constant, Discriminator.Kind kind) {
    }

    private static final Set<String> EQUALITY_CALLS = Set.of("equals", "equalsIgnoreCase", "contentEquals");
    private static final Set<BinaryExpr.Operator> JOINING = Set.of(BinaryExpr.Operator.AND, BinaryExpr.Operator.OR,
            BinaryExpr.Operator.BINARY_AND, BinaryExpr.Operator.BINARY_OR, BinaryExpr.Operator.XOR);
    private static final Set<UnaryExpr.Operator> INCREMENTS = Set.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT,
            UnaryExpr.Operator.POSTFIX_DECREMENT);
    /** Los mensajes de un filtro cuyo argumento decide qué elementos siguen (E-157). */
    private static final Set<String> FILTERS = Set.of("filter", "anyMatch", "allMatch", "noneMatch", "takeWhile",
            "dropWhile", "removeIf");
    /** Los mensajes que cambian una colección o ejecutan algo: el otro lado de un cortocircuito con efectos. */
    private static final Set<String> MUTATORS = Set.of("add", "addAll", "put", "putAll", "remove", "removeAll", "set",
            "clear", "offer", "push", "accept", "run", "apply", "addFirst", "addLast");

    private DispatchShape() {
    }

    /** Las pruebas de discriminador del código, en orden de recorrido. */
    static List<Test> testsIn(CodeBody body) {
        List<Test> tests = new ArrayList<>();
        for (Node node : body.nodes()) {
            if (node instanceof BinaryExpr binary && (binary.getOperator() == BinaryExpr.Operator.EQUALS
                    || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)) {
                equality(body, node, binary.getLeft(), binary.getRight()).ifPresent(tests::add);
            } else if (node instanceof MethodCallExpr call) {
                operands(call).flatMap(pair -> equality(body, node, pair.get(0), pair.get(1))).ifPresent(tests::add);
            } else if (node instanceof SwitchStmt switchStmt) {
                tests.addAll(cases(body, switchStmt.getSelector(), switchStmt.getEntries()));
            } else if (node instanceof SwitchExpr switchExpr) {
                tests.addAll(cases(body, switchExpr.getSelector(), switchExpr.getEntries()));
            }
        }
        return tests;
    }

    /** Los dos lados de {@code a.equals(b)} o de {@code Objects.equals(a, b)}. */
    static Optional<List<Expression>> operands(MethodCallExpr call) {
        if (EQUALITY_CALLS.contains(call.getNameAsString()) && call.getArguments().size() == 1
                && call.getScope().isPresent()) {
            return Optional.of(List.of(call.getScope().get(), call.getArgument(0)));
        }
        if (call.getNameAsString().equals("equals") && call.getArguments().size() == 2 && call.getScope()
                .filter(scope -> scope.toString().equals("Objects") || scope.toString().equals("java.util.Objects"))
                .isPresent()) {
            return Optional.of(List.of(call.getArgument(0), call.getArgument(1)));
        }
        return Optional.empty();
    }

    private static Optional<Test> equality(CodeBody body, Node node, Expression one, Expression other) {
        Optional<Discriminator.Constant> first = Discriminator.constant(one, false, Optional.empty());
        Optional<Discriminator.Constant> second = Discriminator.constant(other, false, Optional.empty());
        if (first.isPresent() == second.isPresent()) {
            return Optional.empty();
        }
        Discriminator.Constant constant = first.orElseGet(second::get);
        Expression subject = first.isPresent() ? other : one;
        if (MaskedTest.isGeneric(subject)) {
            return Optional.empty();
        }
        Optional<MaskedTest.Masked> masked = MaskedTest.of(subject);
        return Optional.of(new Test(body, node, decisionOf(node), masked.map(MaskedTest.Masked::subject).orElse(subject),
                masked.map(found -> found.mask() + "=").orElse("") + constant.text(), constant.kind()));
    }

    private static List<Test> cases(CodeBody body, Expression selector, List<SwitchEntry> entries) {
        List<Test> tests = new ArrayList<>();
        if (MaskedTest.isGeneric(selector)) {
            return tests;
        }
        Optional<MaskedTest.Masked> masked = MaskedTest.of(selector);
        Expression subject = masked.map(MaskedTest.Masked::subject).orElse(selector);
        String mask = masked.map(found -> found.mask() + "=").orElse("");
        for (SwitchEntry entry : entries) {
            for (Expression label : entry.getLabels()) {
                Discriminator.constant(label, true, Optional.of(selector)).ifPresent(constant -> tests.add(new Test(body,
                        label, entry, subject, mask + constant.text(), constant.kind())));
            }
        }
        return tests;
    }

    /**
     * La condición entera que contiene a la prueba: se sube por paréntesis, negaciones, {@code && || & | ^} y la
     * comparación con un literal booleano.
     */
    static Node decisionOf(Node node) {
        Node current = node;
        while (current.getParentNode().isPresent()) {
            Node parent = current.getParentNode().get();
            boolean joins = parent instanceof EnclosedExpr
                    || parent instanceof UnaryExpr unary && unary.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT
                    || parent instanceof BinaryExpr binary && (JOINING.contains(binary.getOperator())
                            || isBooleanComparison(binary));
            if (!joins) {
                return current;
            }
            current = parent;
        }
        return current;
    }

    /** Si el nodo es parte de la condición de una rama: un {@code if}, un ternario, un bucle o la guarda de un {@code case}. */
    static boolean decidesABranch(Node node) {
        Node decision = decisionOf(node);
        Node parent = decision.getParentNode().orElse(null);
        return parent instanceof IfStmt branch && branch.getCondition() == decision
                || parent instanceof ConditionalExpr conditional && conditional.getCondition() == decision
                || parent instanceof WhileStmt loop && loop.getCondition() == decision
                || parent instanceof DoStmt loop && loop.getCondition() == decision
                || parent instanceof ForStmt loop && loop.getCompare().filter(compare -> compare == decision).isPresent()
                || parent instanceof SwitchEntry entry && entry.getGuard().filter(guard -> guard == decision).isPresent()
                || shortCircuitsEffects(node, decision);
    }

    /** Si la referencia es el predicado de un filtro ({@code Optional.filter(Rol::bandera)}, E-157). */
    static boolean filtersWith(MethodReferenceExpr reference) {
        return reference.getParentNode().filter(MethodCallExpr.class::isInstance).map(MethodCallExpr.class::cast)
                .filter(call -> FILTERS.contains(call.getNameAsString()) && call.getArguments().contains(reference))
                .isPresent();
    }

    private static boolean isBooleanComparison(BinaryExpr binary) {
        return (binary.getOperator() == BinaryExpr.Operator.EQUALS || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)
                && (binary.getLeft() instanceof BooleanLiteralExpr || binary.getRight() instanceof BooleanLiteralExpr);
    }

    /** Si el nodo está a la izquierda de un {@code &&} o un {@code ||} cuyo lado derecho tiene efectos (E-157). */
    private static boolean shortCircuitsEffects(Node node, Node decision) {
        Node current = node;
        while (current != decision && current.getParentNode().isPresent()) {
            Node parent = current.getParentNode().get();
            if (parent instanceof BinaryExpr binary && (binary.getOperator() == BinaryExpr.Operator.AND
                    || binary.getOperator() == BinaryExpr.Operator.OR) && binary.getLeft() == current
                    && hasEffects(binary.getRight())) {
                return true;
            }
            current = parent;
        }
        return false;
    }

    private static boolean hasEffects(Expression expression) {
        return expression.findFirst(AssignExpr.class).isPresent()
                || expression.findFirst(UnaryExpr.class, unary -> INCREMENTS.contains(unary.getOperator())).isPresent()
                || expression.findFirst(MethodCallExpr.class, call -> MUTATORS.contains(call.getNameAsString()))
                        .isPresent();
    }
}
