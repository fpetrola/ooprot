package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.AssertStmt;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.EmptyStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * Si el cuerpo de un método sin parámetros contesta siempre lo mismo sin mirar al objeto (E-107, E-112, D-104). Pliega
 * las formas baratas y deterministas de una constante:
 * <ul>
 * <li>expresiones: literales (no {@code null}), {@code Boolean.TRUE}/{@code FALSE}, {@code Boolean.valueOf(c)},
 *     paréntesis, casts, operadores sobre constantes ({@code !false}, {@code 1 == 1}), mensajes a constantes con
 *     argumentos constantes ({@code "x".isEmpty()}), un ternario con condición constante o con dos ramas iguales, la
 *     identidad ({@code this != null}, {@code new X() != null}, {@code x.equals(x)}, {@code equals(this)}, {@code x == x})
 *     y la llamada a un método privado sin parámetros de la misma clase que contesta una constante;</li>
 * <li>sentencias: bloques anidados, {@code assert} y sentencias vacías se ignoran; una local de un solo valor
 *     constante que no se reasigna; un {@code if} cuya rama devuelve la misma constante que el {@code return} que lo
 *     sigue.</li>
 * </ul>
 * Lo que no pliega (una lambda, {@code List.of().isEmpty()}, un cálculo con el estado que siempre da lo mismo) queda
 * abierto (E-112, E-107).
 */
final class ConstantAnswer {

    private static final Set<String> BOOLEAN_CONSTANTS = Set.of("Boolean.TRUE", "Boolean.FALSE", "java.lang.Boolean.TRUE",
            "java.lang.Boolean.FALSE");
    private static final int MAX_DEPTH = 3;

    /** Un valor constante: el texto canónico basta para comparar dos ramas o dos retornos. */
    private record Constant(String value) {
    }

    private final TypeDeclaration<?> owner;

    ConstantAnswer(TypeDeclaration<?> owner) {
        this.owner = owner;
    }

    /** Si el método contesta siempre la misma constante. */
    boolean answersAConstant(MethodDeclaration method) {
        return answerOf(method, 0).isPresent();
    }

    private Optional<Constant> answerOf(MethodDeclaration method, int depth) {
        if (depth > MAX_DEPTH || !method.getParameters().isEmpty() || method.getBody().isEmpty()) {
            return Optional.empty();
        }
        return answerOf(flatten(method.getBody().get().getStatements()), method, depth);
    }

    private Optional<Constant> answerOf(List<Statement> statements, MethodDeclaration method, int depth) {
        if (statements.isEmpty()) {
            return Optional.empty();
        }
        Statement first = statements.getFirst();
        List<Statement> rest = statements.subList(1, statements.size());
        if (first instanceof ReturnStmt returned) {
            return returned.getExpression().flatMap(expression -> valueOf(expression, method, depth));
        }
        if (first instanceof IfStmt branch && branch.getElseStmt().isEmpty()) {
            Optional<Constant> then = answerOf(flatten(List.of(branch.getThenStmt())), method, depth);
            Optional<Constant> after = answerOf(rest, method, depth);
            return then.isPresent() && then.equals(after) ? then : Optional.empty();
        }
        if (first instanceof ExpressionStmt expression && expression.getExpression() instanceof VariableDeclarationExpr local
                && local.getVariables().size() == 1) {
            return answerOf(rest, method, depth);
        }
        return Optional.empty();
    }

    /** Las sentencias con los bloques anidados abiertos y sin {@code assert} ni sentencias vacías. */
    private static List<Statement> flatten(List<Statement> statements) {
        List<Statement> flat = new ArrayList<>();
        for (Statement statement : statements) {
            if (statement instanceof BlockStmt block) {
                flat.addAll(flatten(block.getStatements()));
            } else if (!(statement instanceof AssertStmt) && !(statement instanceof EmptyStmt)) {
                flat.add(statement);
            }
        }
        return flat;
    }

    private Optional<Constant> valueOf(Expression expression, MethodDeclaration method, int depth) {
        if (expression.isLiteralExpr()) {
            return expression.isNullLiteralExpr() ? Optional.empty() : Optional.of(new Constant(expression.toString()));
        }
        if (expression.isEnclosedExpr()) {
            return valueOf(expression.asEnclosedExpr().getInner(), method, depth);
        }
        if (expression.isCastExpr()) {
            return valueOf(expression.asCastExpr().getExpression(), method, depth);
        }
        if (expression.isFieldAccessExpr()) {
            String text = expression.toString();
            return BOOLEAN_CONSTANTS.contains(text) ? Optional.of(new Constant(text.endsWith("TRUE") ? "true" : "false"))
                    : Optional.empty();
        }
        if (expression.isUnaryExpr()) {
            UnaryExpr unary = expression.asUnaryExpr();
            return valueOf(unary.getExpression(), method, depth).map(inner -> negated(unary.getOperator(), inner));
        }
        if (expression.isBinaryExpr()) {
            return binary(expression.asBinaryExpr(), method, depth);
        }
        if (expression.isConditionalExpr()) {
            var conditional = expression.asConditionalExpr();
            Optional<Constant> condition = valueOf(conditional.getCondition(), method, depth);
            if (condition.isPresent() && Set.of("true", "false").contains(condition.get().value())) {
                return valueOf("true".equals(condition.get().value()) ? conditional.getThenExpr()
                        : conditional.getElseExpr(), method, depth);
            }
            Optional<Constant> then = valueOf(conditional.getThenExpr(), method, depth);
            return then.isPresent() && then.equals(valueOf(conditional.getElseExpr(), method, depth)) ? then
                    : Optional.empty();
        }
        if (expression.isNameExpr()) {
            return localValue(expression.asNameExpr(), method, depth);
        }
        if (expression.isMethodCallExpr()) {
            return call(expression.asMethodCallExpr(), method, depth);
        }
        return Optional.empty();
    }

    private static Constant negated(UnaryExpr.Operator operator, Constant inner) {
        if (operator == UnaryExpr.Operator.LOGICAL_COMPLEMENT && Set.of("true", "false").contains(inner.value())) {
            return new Constant("true".equals(inner.value()) ? "false" : "true");
        }
        return new Constant(operator.asString() + inner.value());
    }

    private Optional<Constant> binary(BinaryExpr binary, MethodDeclaration method, int depth) {
        boolean equality = binary.getOperator() == BinaryExpr.Operator.EQUALS
                || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS;
        if (equality) {
            Optional<Boolean> identity = identity(binary.getLeft(), binary.getRight());
            if (identity.isPresent()) {
                boolean equal = identity.get();
                return Optional.of(new Constant(String.valueOf(binary.getOperator() == BinaryExpr.Operator.EQUALS
                        ? equal : !equal)));
            }
        }
        Optional<Constant> left = valueOf(binary.getLeft(), method, depth);
        Optional<Constant> right = valueOf(binary.getRight(), method, depth);
        if (left.isEmpty() || right.isEmpty()) {
            return Optional.empty();
        }
        if (equality) {
            boolean equal = left.get().equals(right.get());
            return Optional.of(new Constant(String.valueOf(binary.getOperator() == BinaryExpr.Operator.EQUALS
                    ? equal : !equal)));
        }
        return Optional.of(new Constant("(" + left.get().value() + binary.getOperator().asString()
                + right.get().value() + ")"));
    }

    /**
     * {@code this != null} y {@code new X() != null} (nunca nulos), {@code x == x} con el mismo nombre de los dos lados:
     * si los dos lados son iguales ({@code true}) o distintos ({@code false}) sin mirar valores.
     */
    private static Optional<Boolean> identity(Expression left, Expression right) {
        Expression one = unwrapped(left);
        Expression other = unwrapped(right);
        if (other.isNullLiteralExpr() && (one.isThisExpr() || one.isObjectCreationExpr())
                || one.isNullLiteralExpr() && (other.isThisExpr() || other.isObjectCreationExpr())) {
            return Optional.of(false);
        }
        if ((one.isNameExpr() || one.isThisExpr()) && one.equals(other)) {
            return Optional.of(true);
        }
        return Optional.empty();
    }

    private static Expression unwrapped(Expression expression) {
        Expression value = expression;
        while (value.isEnclosedExpr() || value.isCastExpr()) {
            value = value.isEnclosedExpr() ? value.asEnclosedExpr().getInner() : value.asCastExpr().getExpression();
        }
        return value;
    }

    private Optional<Constant> call(MethodCallExpr call, MethodDeclaration method, int depth) {
        String selector = call.getNameAsString();
        if ("equals".equals(selector) && call.getArguments().size() == 1) {
            Expression receiver = call.getScope().map(ConstantAnswer::unwrapped)
                    .orElseGet(com.github.javaparser.ast.expr.ThisExpr::new);
            Expression argument = unwrapped(call.getArgument(0));
            if ((receiver.isNameExpr() || receiver.isThisExpr()) && receiver.equals(argument)) {
                return Optional.of(new Constant("true"));
            }
        }
        if ("valueOf".equals(selector) && call.getArguments().size() == 1 && call.getScope()
                .map(scope -> Set.of("Boolean", "java.lang.Boolean").contains(scope.toString())).orElse(false)) {
            return valueOf(call.getArgument(0), method, depth);
        }
        if (call.getScope().isEmpty() && call.getArguments().isEmpty()) {
            return owner.getMethodsByName(selector).stream()
                    .filter(candidate -> candidate.isPrivate() && candidate.getParameters().isEmpty())
                    .findFirst().flatMap(helper -> answerOf(helper, depth + 1));
        }
        if (call.getScope().isPresent() && valueOf(call.getScope().get(), method, depth).isPresent()) {
            List<String> arguments = new ArrayList<>();
            for (Expression argument : call.getArguments()) {
                Optional<Constant> value = valueOf(argument, method, depth);
                if (value.isEmpty()) {
                    return Optional.empty();
                }
                arguments.add(value.get().value());
            }
            return Optional.of(new Constant(call.getScope().get() + "." + selector + arguments));
        }
        return Optional.empty();
    }

    /** Una local del método con un solo valor constante, que no se reasigna. */
    private Optional<Constant> localValue(NameExpr name, MethodDeclaration method, int depth) {
        String local = name.getNameAsString();
        List<VariableDeclarator> declared = method.findAll(VariableDeclarator.class,
                candidate -> candidate.getNameAsString().equals(local)
                        && candidate.getParentNode().filter(VariableDeclarationExpr.class::isInstance).isPresent());
        boolean reassigned = method.findAll(AssignExpr.class).stream().map(AssignExpr::getTarget)
                .anyMatch(target -> target instanceof NameExpr assigned && assigned.getNameAsString().equals(local));
        if (declared.size() != 1 || reassigned) {
            return Optional.empty();
        }
        return declared.getFirst().getInitializer().flatMap(initial -> valueOf(initial, method, depth));
    }
}
