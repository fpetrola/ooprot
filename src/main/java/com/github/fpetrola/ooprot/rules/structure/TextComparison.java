package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.type.Type;

/**
 * Una comparación de un campo de texto propio contra un parámetro de texto o contra el mismo campo de otra instancia
 * ({@code PRIMITIVE_RECOGNITION}, D-152; {@code replacePrimitiveWithObject}, D-153). Los dos lados se llevan a su raíz
 * atravesando las normalizaciones del JDK ({@code trim}, {@code toLowerCase}, {@code Normalizer.normalize}...) y los
 * métodos propios de texto a texto con un argumento. Solo la forma, sin resolver tipos: el texto es {@code String}
 * escrito.
 */
public final class TextComparison {

    private static final Set<String> COMPARISONS = Set.of("equals", "equalsIgnoreCase", "compareTo",
            "compareToIgnoreCase", "contentEquals");
    private static final Set<String> NORMALIZERS = Set.of("trim", "strip", "stripLeading", "stripTrailing",
            "toLowerCase", "toUpperCase", "replace", "replaceAll", "intern");

    private final Expression node;
    private final String operator;
    private final String field;
    private final Expression fieldSide;
    private final Expression otherSide;
    private final Expression fieldRoot;
    private final Expression otherRoot;
    private final Optional<Integer> parameterIndex;
    private final String other;
    private final boolean direct;

    private TextComparison(Expression node, String operator, String field, Expression fieldSide, Expression otherSide,
            Expression fieldRoot, Expression otherRoot, Optional<Integer> parameterIndex, String other, boolean direct) {
        this.fieldRoot = fieldRoot;
        this.otherRoot = otherRoot;
        this.node = node;
        this.operator = operator;
        this.field = field;
        this.fieldSide = fieldSide;
        this.otherSide = otherSide;
        this.parameterIndex = parameterIndex;
        this.other = other;
        this.direct = direct;
    }

    /** Si el tipo escrito es texto. */
    public static boolean isText(Type type) {
        String written = type.asString();
        return written.equals("String") || written.equals("java.lang.String");
    }

    /** Los campos de instancia de texto del tipo (las componentes de un record también). */
    public static Set<String> textFields(TypeDeclaration<?> type) {
        Set<String> fields = new LinkedHashSet<>();
        for (FieldDeclaration declaration : type.getFields()) {
            if (!declaration.isStatic()) {
                declaration.getVariables().stream().filter(variable -> isText(variable.getType()))
                        .forEach(variable -> fields.add(variable.getNameAsString()));
            }
        }
        if (type instanceof RecordDeclaration record) {
            record.getParameters().stream().filter(parameter -> isText(parameter.getType()))
                    .forEach(parameter -> fields.add(parameter.getNameAsString()));
        }
        return fields;
    }

    /** Cuántos campos de instancia tiene el tipo (con las componentes de un record). */
    public static int instanceFieldCount(TypeDeclaration<?> type) {
        int count = (int) type.getFields().stream().filter(declaration -> !declaration.isStatic())
                .mapToLong(declaration -> declaration.getVariables().size()).sum();
        return type instanceof RecordDeclaration record ? count + record.getParameters().size() : count;
    }

    /** Las comparaciones del método entre un campo de texto propio y un parámetro u otra instancia. */
    public static List<TextComparison> in(TypeDeclaration<?> type, MethodDeclaration method, Set<String> textFields) {
        List<TextComparison> found = new ArrayList<>();
        Set<String> locals = new LinkedHashSet<>();
        method.findAll(VariableDeclarator.class).forEach(variable -> locals.add(variable.getNameAsString()));
        method.findAll(LambdaExpr.class).forEach(lambda -> lambda.getParameters()
                .forEach(parameter -> locals.add(parameter.getNameAsString())));
        List<String> parameters = method.getParameters().stream().map(Parameter::getNameAsString).toList();
        method.getBody().ifPresent(body -> body.walk(Expression.class, expression -> sides(expression).ifPresent(sides -> {
            Expression left = root(type, sides[0]);
            Expression right = root(type, sides[1]);
            String operator = operatorOf(expression);
            boolean direct = left == sides[0] && right == sides[1];
            Optional<String> leftField = ownField(left, textFields, parameters, locals);
            Optional<String> rightField = ownField(right, textFields, parameters, locals);
            if (leftField.isPresent()) {
                other(type, method, right, textFields, parameters, locals).ifPresent(other -> found.add(new TextComparison(
                        expression, operator, leftField.get(), sides[0], sides[1], left, right, index(parameters, right), other,
                        direct)));
            } else if (rightField.isPresent()) {
                other(type, method, left, textFields, parameters, locals).ifPresent(other -> found.add(new TextComparison(
                        expression, operator, rightField.get(), sides[1], sides[0], right, left, index(parameters, left), other,
                        direct)));
            }
        })));
        return found;
    }

    /** La expresión de la comparación entera. */
    public Expression node() {
        return node;
    }

    /** {@code equals}, {@code equalsIgnoreCase}, {@code compareTo}, {@code ==}... ({@code Objects.equals} es {@code equals}). */
    public String operator() {
        return operator;
    }

    public String field() {
        return field;
    }

    /** El lado del campo, tal como está escrito (con su normalización, si la tiene). */
    public Expression fieldSide() {
        return fieldSide;
    }

    /** El otro lado, tal como está escrito. */
    public Expression otherSide() {
        return otherSide;
    }

    /** El campo, sin normalizaciones ({@code ciudad} o {@code this.ciudad}). */
    public Expression fieldRoot() {
        return fieldRoot;
    }

    /** El otro valor, sin normalizaciones (el parámetro u {@code otra.ciudad}). */
    public Expression otherRoot() {
        return otherRoot;
    }

    /** El índice del parámetro comparado, si el otro lado es un parámetro. */
    public Optional<Integer> parameterIndex() {
        return parameterIndex;
    }

    /** Qué se compara del otro lado: el parámetro o {@code otra.campo}. */
    public String other() {
        return other;
    }

    /** Si los dos lados son el campo y el otro valor sin normalización. */
    public boolean isDirect() {
        return direct;
    }

    public String expression() {
        return node.toString();
    }

    private static Optional<Integer> index(List<String> parameters, Expression root) {
        return root instanceof NameExpr name && parameters.contains(name.getNameAsString())
                ? Optional.of(parameters.indexOf(name.getNameAsString())) : Optional.empty();
    }

    private static Optional<Expression[]> sides(Expression expression) {
        if (expression instanceof MethodCallExpr call && call.getArguments().size() == 1 && call.getScope().isPresent()
                && COMPARISONS.contains(call.getNameAsString()) && !isObjects(call.getScope().get())) {
            return Optional.of(new Expression[] {call.getScope().get(), call.getArgument(0)});
        }
        if (expression instanceof MethodCallExpr call && call.getNameAsString().equals("equals")
                && call.getArguments().size() == 2 && call.getScope().filter(TextComparison::isObjects).isPresent()) {
            return Optional.of(new Expression[] {call.getArgument(0), call.getArgument(1)});
        }
        if (expression instanceof BinaryExpr binary && (binary.getOperator() == BinaryExpr.Operator.EQUALS
                || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)) {
            return Optional.of(new Expression[] {binary.getLeft(), binary.getRight()});
        }
        return Optional.empty();
    }

    private static String operatorOf(Expression expression) {
        if (expression instanceof MethodCallExpr call) {
            return call.getNameAsString();
        }
        return ((BinaryExpr) expression).getOperator().asString();
    }

    private static boolean isObjects(Expression scope) {
        String written = scope.toString();
        return written.equals("Objects") || written.equals("java.util.Objects");
    }

    /** La raíz de un lado: sin paréntesis, sin normalizaciones del JDK y sin métodos propios de texto a texto. */
    static Expression root(TypeDeclaration<?> type, Expression side) {
        Expression current = side;
        while (true) {
            if (current instanceof EnclosedExpr enclosed) {
                current = enclosed.getInner();
            } else if (current instanceof MethodCallExpr call && call.getScope().isPresent()
                    && NORMALIZERS.contains(call.getNameAsString()) && !(call.getScope().get() instanceof ThisExpr)) {
                current = call.getScope().get();
            } else if (current instanceof MethodCallExpr call && call.getNameAsString().equals("normalize")
                    && call.getArguments().size() >= 1
                    && call.getScope().filter(scope -> scope.toString().endsWith("Normalizer")).isPresent()) {
                current = call.getArgument(0);
            } else if (current instanceof MethodCallExpr call && call.getArguments().size() == 1
                    && call.getScope().filter(scope -> !(scope instanceof ThisExpr)).isEmpty()
                    && isOwnTextFunction(type, call.getNameAsString())) {
                current = call.getArgument(0);
            } else {
                return current;
            }
        }
    }

    private static boolean isOwnTextFunction(TypeDeclaration<?> type, String name) {
        return type.getMethodsByName(name).stream().anyMatch(method -> method.getParameters().size() == 1
                && isText(method.getParameter(0).getType()) && isText(method.getType()));
    }

    private static Optional<String> ownField(Expression root, Set<String> textFields, List<String> parameters,
            Set<String> locals) {
        if (root instanceof NameExpr name && textFields.contains(name.getNameAsString())
                && !parameters.contains(name.getNameAsString()) && !locals.contains(name.getNameAsString())) {
            return Optional.of(name.getNameAsString());
        }
        if (root instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                && textFields.contains(access.getNameAsString())) {
            return Optional.of(access.getNameAsString());
        }
        return Optional.empty();
    }

    /** El otro lado, si es un parámetro de texto o el campo de texto de otra instancia del mismo tipo. */
    private static Optional<String> other(TypeDeclaration<?> type, MethodDeclaration method, Expression root,
            Set<String> textFields, List<String> parameters, Set<String> locals) {
        if (root instanceof NameExpr name && parameters.contains(name.getNameAsString())
                && !locals.contains(name.getNameAsString())
                && isText(method.getParameter(parameters.indexOf(name.getNameAsString())).getType())) {
            return Optional.of(name.getNameAsString());
        }
        if (root instanceof FieldAccessExpr access && access.getScope() instanceof NameExpr scope
                && parameters.contains(scope.getNameAsString()) && textFields.contains(access.getNameAsString())
                && method.getParameter(parameters.indexOf(scope.getNameAsString())).getType().asString()
                        .equals(type.getNameAsString())) {
            return Optional.of(access.toString());
        }
        return Optional.empty();
    }

    /** Si el nodo está dentro de la comparación. */
    public boolean contains(Node candidate) {
        return candidate.findAncestor(Expression.class, ancestor -> ancestor == node).isPresent() || candidate == node;
    }
}
