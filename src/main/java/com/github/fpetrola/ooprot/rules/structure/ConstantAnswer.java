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
import com.github.javaparser.ast.expr.LambdaExpr;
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
import com.github.javaparser.ast.expr.ThisExpr;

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
 * Desde el tramo 8a (D-137) pliega también la lambda sin parámetros invocada en el acto (en una local que no se reasigna
 * o con un cast), {@code List.of(...)}/{@code Set.of(...)}/{@code Map.of(...)} con argumentos constantes seguido de
 * {@code isEmpty()} o {@code size()}, y la concatenación de literales ({@code "tar" + "jeta"} es {@code "tarjeta"}).
 * Para una etiqueta de tipo (E-111, E-118) admite parámetros que el cuerpo no usa. Lo que no pliega (un cálculo con el
 * estado que siempre da lo mismo) queda abierto (E-107). Lo comparten {@code TYPE_FLAG}, {@code TYPE_LABEL} y
 * {@code TYPE_DISPATCH}.
 */
public final class ConstantAnswer {

    private static final Set<String> BOOLEAN_CONSTANTS = Set.of("Boolean.TRUE", "Boolean.FALSE", "java.lang.Boolean.TRUE",
            "java.lang.Boolean.FALSE");
    private static final int MAX_DEPTH = 3;

    /** Un valor constante: el texto canónico basta para comparar dos ramas o dos retornos. */
    private record Constant(String value) {
    }

    private final TypeDeclaration<?> owner;

    public ConstantAnswer(TypeDeclaration<?> owner) {
        this.owner = owner;
    }

    /** Si el método, sin parámetros, contesta siempre la misma constante. */
    public boolean answersAConstant(MethodDeclaration method) {
        return answerOf(method, 0).isPresent();
    }

    /** El texto canónico de la constante con que contesta el método sin parámetros, o vacío. */
    public Optional<String> constantOf(MethodDeclaration method) {
        return answerOf(method, 0).map(Constant::value);
    }

    /**
     * El texto canónico de la constante con que contesta el método, con parámetros que el cuerpo no usa (el adorno de
     * E-111), o vacío.
     */
    public Optional<String> constantIgnoringParameters(MethodDeclaration method) {
        if (method.getBody().isEmpty() || method.getParameters().stream().anyMatch(parameter -> method.getBody().get()
                .findFirst(NameExpr.class, name -> name.getNameAsString().equals(parameter.getNameAsString()))
                .isPresent())) {
            return Optional.empty();
        }
        return answerOf(flatten(method.getBody().get().getStatements()), method, 0).map(Constant::value);
    }

    /**
     * El texto canónico de la constante a la que se pliega una expresión escrita en el método (una concatenación de
     * literales, una local que no se reasigna), o vacío. Lo usa {@code TYPE_DISPATCH} para la constante armada (E-154).
     */
    public Optional<String> constantOf(Expression expression, MethodDeclaration method) {
        return valueOf(expression, method, 0).map(Constant::value);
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
        if (binary.getOperator() == BinaryExpr.Operator.PLUS && (isText(left.get()) || isText(right.get()))
                && isLiteral(left.get()) && isLiteral(right.get())) {
            return Optional.of(new Constant("\"" + raw(left.get()) + raw(right.get()) + "\""));
        }
        return Optional.of(new Constant("(" + left.get().value() + binary.getOperator().asString()
                + right.get().value() + ")"));
    }

    private static boolean isText(Constant constant) {
        return constant.value().length() >= 2 && constant.value().startsWith("\"") && constant.value().endsWith("\"");
    }

    /** Un literal de texto, carácter o entero (lo que se concatena sin cambiar de forma). */
    private static boolean isLiteral(Constant constant) {
        return isText(constant) || constant.value().matches("'.+'|-?[0-9]+");
    }

    private static String raw(Constant constant) {
        String value = constant.value();
        return isText(constant) || value.startsWith("'") ? value.substring(1, value.length() - 1) : value;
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
                    .orElseGet(ThisExpr::new);
            Expression argument = unwrapped(call.getArgument(0));
            if ((receiver.isNameExpr() || receiver.isThisExpr()) && receiver.equals(argument)) {
                return Optional.of(new Constant("true"));
            }
        }
        if ("valueOf".equals(selector) && call.getArguments().size() == 1 && call.getScope()
                .map(scope -> Set.of("Boolean", "java.lang.Boolean").contains(scope.toString())).orElse(false)) {
            return valueOf(call.getArgument(0), method, depth);
        }
        Optional<LambdaExpr> lambda = call.getArguments().isEmpty() ? call.getScope()
                .flatMap(scope -> immediateLambda(scope, method)) : Optional.empty();
        if (lambda.isPresent()) {
            return lambdaValue(lambda.get(), method, depth);
        }
        Optional<Constant> collection = emptyCollectionQuestion(call, method, depth);
        if (collection.isPresent()) {
            return collection;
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

    /** Una lambda sin parámetros invocada en el acto: escrita ahí (con un cast) o en una local que no se reasigna. */
    private Optional<LambdaExpr> immediateLambda(Expression scope, MethodDeclaration method) {
        Expression value = unwrapped(scope);
        if (value instanceof NameExpr name) {
            value = onlyValueOf(name.getNameAsString(), method).map(ConstantAnswer::unwrapped).orElse(value);
        }
        return value instanceof LambdaExpr lambda && lambda.getParameters().isEmpty() ? Optional.of(lambda)
                : Optional.empty();
    }

    private Optional<Constant> lambdaValue(LambdaExpr lambda, MethodDeclaration method, int depth) {
        Statement body = lambda.getBody();
        if (body instanceof ExpressionStmt expression) {
            return valueOf(expression.getExpression(), method, depth);
        }
        return body instanceof BlockStmt block ? answerOf(flatten(block.getStatements()), method, depth)
                : Optional.empty();
    }

    /** {@code List.of(...).isEmpty()} o {@code .size()} con argumentos constantes (también {@code Set} y {@code Map}). */
    private Optional<Constant> emptyCollectionQuestion(MethodCallExpr call, MethodDeclaration method, int depth) {
        if (!call.getArguments().isEmpty() || !Set.of("isEmpty", "size").contains(call.getNameAsString())
                || !(call.getScope().map(ConstantAnswer::unwrapped).orElse(null) instanceof MethodCallExpr factory)
                || !factory.getNameAsString().equals("of") || factory.getScope().filter(scope -> COLLECTIONS.contains(
                        scope.toString())).isEmpty()) {
            return Optional.empty();
        }
        for (Expression argument : factory.getArguments()) {
            if (valueOf(argument, method, depth).isEmpty()) {
                return Optional.empty();
            }
        }
        int elements = factory.getScope().get().toString().endsWith("Map") ? factory.getArguments().size() / 2
                : factory.getArguments().size();
        return Optional.of(new Constant(call.getNameAsString().equals("isEmpty") ? String.valueOf(elements == 0)
                : String.valueOf(elements)));
    }

    private static final Set<String> COLLECTIONS = Set.of("List", "Set", "Map", "java.util.List", "java.util.Set",
            "java.util.Map");

    /** El único valor de una local del método que no se reasigna, o vacío. */
    private static Optional<Expression> onlyValueOf(String local, MethodDeclaration method) {
        List<VariableDeclarator> declared = method.findAll(VariableDeclarator.class,
                candidate -> candidate.getNameAsString().equals(local)
                        && candidate.getParentNode().filter(VariableDeclarationExpr.class::isInstance).isPresent());
        boolean reassigned = method.findAll(AssignExpr.class).stream().map(AssignExpr::getTarget)
                .anyMatch(target -> target instanceof NameExpr assigned && assigned.getNameAsString().equals(local));
        if (declared.size() != 1 || reassigned) {
            return Optional.empty();
        }
        return declared.getFirst().getInitializer();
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
