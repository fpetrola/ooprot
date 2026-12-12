package com.github.fpetrola.ooprot.metrics;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.ArrayAccessExpr;
import com.github.javaparser.ast.expr.ArrayCreationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.stmt.YieldStmt;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;

/**
 * La procedencia de lo que devuelve un método respecto del estado de su objeto (D-069, E-072 a E-074): sigue
 * los alias locales (también reasignados o declarados sin valor), los arreglos y contenedores armados con el
 * campo, el {@code for} que lo recorre sin elegir, el {@code Supplier} que lo devuelve, las ramas de un
 * ternario o un {@code switch}, y los envoltorios e identidades que no cambian el dato: {@code Optional.of(f).get()},
 * {@code List.of(f).get(0)}, {@code Objects.requireNonNull(Else)}, copias y vistas de colecciones
 * ({@code entrySet}, {@code keySet}, {@code values}, {@code stream().toList()}, {@code collect(toMap(...))}),
 * {@code f + 0}, {@code -(-f)}, {@code Math.max(f, f)}, {@code Integer.valueOf(f)}, {@code String.valueOf(f)},
 * {@code f.add(ZERO)}, {@code f.negate().negate()}, {@code f.toString()}, {@code f.trim()},
 * {@code f.doubleValue()}, {@code f.setScale(n)}.
 *
 * <p>Las otras sentencias no importan. Un valor calculado con el campo y otra cosa ({@code monto.multiply(cantidad)},
 * {@code precios.get(libro)}, {@code unidades - otra}) no sale del estado propio: es comportamiento. Un
 * elemento elegido por una condición dentro de un {@code for} es una búsqueda, no un getter. Un parámetro no es
 * relleno: un valor que puede ser el campo o un parámetro no cuenta como del estado propio (queda en E-072).
 */
final class FieldProvenance {

    private static final Set<String> WRAPPING_STATICS = Set.of("Optional.of", "Optional.ofNullable", "List.of", "Set.of",
            "Stream.of", "Arrays.asList", "Map.of", "Map.entry", "List.copyOf", "Set.copyOf", "Map.copyOf",
            "Objects.requireNonNull", "Objects.requireNonNullElse", "Objects.toString", "String.valueOf",
            "Integer.valueOf", "Long.valueOf", "Double.valueOf", "Float.valueOf", "Short.valueOf", "Byte.valueOf",
            "Boolean.valueOf", "Character.valueOf", "BigDecimal.valueOf", "BigInteger.valueOf",
            "Collections.unmodifiableList", "Collections.unmodifiableSet", "Collections.unmodifiableMap",
            "Collections.unmodifiableCollection", "Collections.unmodifiableSortedSet", "Collections.unmodifiableSortedMap",
            "Collections.unmodifiableNavigableSet", "Collections.unmodifiableNavigableMap",
            "Collections.unmodifiableSequencedCollection");
    /** Estáticas que solo son identidad si todos sus argumentos salen del estado propio ({@code Math.max(f, f)}). */
    private static final Set<String> IDEMPOTENT_STATICS = Set.of("Math.max", "Math.min");
    /** Mensajes al dato que lo devuelven tal cual, convertido o como vista (con argumentos literales a lo sumo). */
    private static final Set<String> NEUTRAL_MESSAGES = Set.of("get", "getFirst", "getLast", "orElseThrow", "findFirst",
            "findAny", "stream", "toList", "entrySet", "keySet", "values", "iterator", "next", "toString", "trim",
            "strip", "intern", "clone", "plus", "stripTrailingZeros", "intValue", "longValue", "doubleValue",
            "floatValue", "shortValue", "byteValue", "booleanValue", "charValue", "sorted", "distinct", "boxed",
            "toArray", "getKey", "getValue", "sequential", "unordered", "setScale", "describeConstable", "orElse");
    /** Mensajes con un argumento que es identidad: {@code add(ZERO)}, {@code multiply(ONE)}, {@code substring(0)}. */
    private static final Set<String> ZERO_ARGUMENT = Set.of("add", "subtract");
    private static final Set<String> ONE_ARGUMENT = Set.of("multiply", "divide");
    private static final Set<String> COLLECTING = Set.of("Collectors.toList", "Collectors.toSet", "Collectors.toMap",
            "Collectors.toUnmodifiableList", "Collectors.toUnmodifiableSet", "Collectors.toUnmodifiableMap",
            "Collectors.toCollection");
    private static final Set<String> SUPPLYING = Set.of("get", "call", "getAsInt", "getAsLong", "getAsDouble",
            "getAsBoolean");
    private static final Set<String> COPYING_COLLECTIONS = Set.of("ArrayList", "LinkedList", "HashSet", "LinkedHashSet",
            "TreeSet", "HashMap", "LinkedHashMap", "TreeMap", "ArrayDeque", "Vector", "EnumMap", "String");

    private static final Set<UnaryExpr.Operator> INCREMENTS = Set.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT, UnaryExpr.Operator.POSTFIX_DECREMENT);

    private final MethodDeclaration method;
    private final Set<String> instanceFields;
    private final Origins origins = new Origins();

    FieldProvenance(MethodDeclaration method, Set<String> instanceFields) {
        this.method = method;
        this.instanceFields = instanceFields;
    }

    /**
     * Los campos de los que sale todo lo que devuelve el método (cada {@code return} fuera de lambdas y clases
     * anónimas sale del estado propio o es relleno, y alguno sale del estado propio); vacío si no.
     */
    Set<String> returnedFields() {
        if (method.getType().isVoidType() || method.getBody().isEmpty()) {
            return Set.of();
        }
        ValueOrigin origin = ValueOrigin.filler();
        for (ReturnStmt returned : method.getBody().get().findAll(ReturnStmt.class)) {
            if (isNested(returned) || returned.getExpression().isEmpty()) {
                continue;
            }
            if (isChosenInLoop(returned)) {
                return Set.of();
            }
            origin = origin.joinedWith(originOf(returned.getExpression().get(), new HashSet<>()));
        }
        return origin.fields();
    }

    private boolean isNested(Node node) {
        Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            if (ancestor.get() instanceof LambdaExpr || ancestor.get() instanceof ObjectCreationExpr creation
                    && creation.getAnonymousClassBody().isPresent()) {
                return true;
            }
            ancestor = ancestor.get().getParentNode();
        }
        return false;
    }

    private ValueOrigin originOf(Expression expression, Set<Node> visiting) {
        ValueOrigin origin = expression.accept(origins, visiting);
        return origin == null ? ValueOrigin.other() : origin;
    }

    private ValueOrigin joined(List<? extends Expression> expressions, Set<Node> visiting) {
        ValueOrigin origin = ValueOrigin.filler();
        for (Expression expression : expressions) {
            origin = origin.joinedWith(originOf(expression, visiting));
        }
        return origin;
    }

    /** Lo que vale un nombre: una variable local (por sus valores), un parámetro, un campo propio o una constante. */
    private ValueOrigin originOfName(NameExpr name, Set<Node> visiting) {
        String identifier = name.getNameAsString();
        if (isLambdaParameter(name, identifier)) {
            return ValueOrigin.other();
        }
        Optional<VariableDeclarator> local = method.findAll(VariableDeclarator.class,
                variable -> variable.getNameAsString().equals(identifier)).stream().findFirst();
        if (local.isPresent()) {
            return visiting.add(local.get()) ? originOfLocal(local.get(), visiting) : ValueOrigin.filler();
        }
        if (method.getParameters().stream().map(Parameter::getNameAsString).anyMatch(identifier::equals)) {
            return ValueOrigin.other();
        }
        if (instanceFields.contains(identifier)) {
            return ValueOrigin.ownField(identifier);
        }
        return isConstantName(identifier) ? ValueOrigin.filler() : ValueOrigin.other();
    }

    private boolean isLambdaParameter(Node node, String identifier) {
        return node.findAncestor(LambdaExpr.class).stream().flatMap(lambda -> lambda.getParameters().stream())
                .anyMatch(parameter -> parameter.getNameAsString().equals(identifier));
    }

    private ValueOrigin originOfLocal(VariableDeclarator local, Set<Node> visiting) {
        Optional<ForEachStmt> loop = local.getParentNode().filter(VariableDeclarationExpr.class::isInstance)
                .flatMap(Node::getParentNode).filter(ForEachStmt.class::isInstance).map(ForEachStmt.class::cast);
        if (loop.isPresent()) {
            return originOf(loop.get().getIterable(), visiting);
        }
        ValueOrigin origin = local.getInitializer().map(initial -> originOf(initial, visiting)).orElse(ValueOrigin.filler());
        String identifier = local.getNameAsString();
        for (AssignExpr assignment : method.findAll(AssignExpr.class, candidate -> candidate.getTarget().isNameExpr()
                && candidate.getTarget().asNameExpr().getNameAsString().equals(identifier))) {
            origin = origin.joinedWith(originOfAssignment(assignment, visiting));
        }
        boolean stepped = !method.findAll(UnaryExpr.class, candidate -> INCREMENTS.contains(candidate.getOperator()) && candidate.getExpression().isNameExpr()
                && candidate.getExpression().asNameExpr().getNameAsString().equals(identifier)).isEmpty();
        return stepped ? ValueOrigin.other() : origin;
    }

    /** {@code a = f} vale lo que vale {@code f}; {@code u += f} fuera de un ciclo es {@code 0 + f}; en un ciclo, acumula. */
    private ValueOrigin originOfAssignment(AssignExpr assignment, Set<Node> visiting) {
        if (assignment.getOperator() == AssignExpr.Operator.ASSIGN) {
            return originOf(assignment.getValue(), visiting);
        }
        boolean additive = assignment.getOperator() == AssignExpr.Operator.PLUS
                || assignment.getOperator() == AssignExpr.Operator.MINUS;
        boolean inLoop = insideLoop(assignment);
        return additive && !inLoop ? originOf(assignment.getValue(), visiting) : ValueOrigin.other();
    }

    private static String withoutJdkPackage(String scope) {
        return scope.replaceFirst("^java\\.(util\\.stream|util\\.function|util|lang|math)\\.", "");
    }

    private static boolean isConstantName(String identifier) {
        return identifier.matches("[A-Z][A-Z0-9_]*");
    }

    private static boolean isNeutralLiteral(Expression operand, String pattern) {
        return operand instanceof LiteralExpr && operand.toString().replaceAll("[lLdDfF]$", "").matches(pattern);
    }

    private static boolean names(Expression expression, String constant) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(constant)
                || expression instanceof FieldAccessExpr access && access.getNameAsString().equals(constant);
    }

    /** El visitor de las formas de expresión. */
    private final class Origins extends GenericVisitorWithDefaults<ValueOrigin, Set<Node>> {

        @Override
        public ValueOrigin defaultAction(Node node, Set<Node> visiting) {
            return node instanceof LiteralExpr ? ValueOrigin.filler() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(NameExpr name, Set<Node> visiting) {
            return originOfName(name, visiting);
        }

        @Override
        public ValueOrigin visit(FieldAccessExpr access, Set<Node> visiting) {
            if (access.getScope() instanceof ThisExpr && instanceFields.contains(access.getNameAsString())) {
                return ValueOrigin.ownField(access.getNameAsString());
            }
            return isConstantName(access.getNameAsString()) ? ValueOrigin.filler() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(EnclosedExpr enclosed, Set<Node> visiting) {
            return originOf(enclosed.getInner(), visiting);
        }

        @Override
        public ValueOrigin visit(CastExpr cast, Set<Node> visiting) {
            return originOf(cast.getExpression(), visiting);
        }

        @Override
        public ValueOrigin visit(AssignExpr assignment, Set<Node> visiting) {
            return originOf(assignment.getValue(), visiting);
        }

        @Override
        public ValueOrigin visit(ConditionalExpr conditional, Set<Node> visiting) {
            return originOf(conditional.getThenExpr(), visiting).joinedWith(originOf(conditional.getElseExpr(), visiting));
        }

        @Override
        public ValueOrigin visit(SwitchExpr switchExpr, Set<Node> visiting) {
            ValueOrigin origin = ValueOrigin.filler();
            for (var entry : switchExpr.getEntries()) {
                if (entry.getStatements().size() == 1 && entry.getStatement(0) instanceof ExpressionStmt result) {
                    origin = origin.joinedWith(originOf(result.getExpression(), visiting));
                }
                for (YieldStmt yield : entry.findAll(YieldStmt.class)) {
                    origin = origin.joinedWith(originOf(yield.getExpression(), visiting));
                }
            }
            return origin;
        }

        @Override
        public ValueOrigin visit(UnaryExpr unary, Set<Node> visiting) {
            if (unary.getOperator() == UnaryExpr.Operator.PLUS) {
                return originOf(unary.getExpression(), visiting);
            }
            Expression inner = unary.getExpression();
            while (inner instanceof EnclosedExpr enclosed) {
                inner = enclosed.getInner();
            }
            if (unary.getOperator() == UnaryExpr.Operator.MINUS && inner instanceof UnaryExpr nested
                    && nested.getOperator() == UnaryExpr.Operator.MINUS) {
                return originOf(nested.getExpression(), visiting);
            }
            return ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(BinaryExpr binary, Set<Node> visiting) {
            Expression left = binary.getLeft();
            Expression right = binary.getRight();
            return switch (binary.getOperator()) {
                case PLUS -> isNeutralLiteral(right, "0+(\\.0*)?|\"\"") ? originOf(left, visiting)
                        : isNeutralLiteral(left, "0+(\\.0*)?|\"\"") ? originOf(right, visiting) : ValueOrigin.other();
                case MINUS -> isNeutralLiteral(right, "0+(\\.0*)?") ? originOf(left, visiting) : ValueOrigin.other();
                case MULTIPLY -> isNeutralLiteral(right, "1(\\.0*)?") ? originOf(left, visiting)
                        : isNeutralLiteral(left, "1(\\.0*)?") ? originOf(right, visiting) : ValueOrigin.other();
                case DIVIDE -> isNeutralLiteral(right, "1(\\.0*)?") ? originOf(left, visiting) : ValueOrigin.other();
                default -> ValueOrigin.other();
            };
        }

        @Override
        public ValueOrigin visit(ArrayAccessExpr access, Set<Node> visiting) {
            return access.getIndex() instanceof LiteralExpr ? originOf(access.getName(), visiting) : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(ArrayCreationExpr creation, Set<Node> visiting) {
            return creation.getInitializer().map(values -> originOf(values, visiting)).orElse(ValueOrigin.other());
        }

        @Override
        public ValueOrigin visit(ArrayInitializerExpr values, Set<Node> visiting) {
            return joined(values.getValues(), visiting);
        }

        @Override
        public ValueOrigin visit(ObjectCreationExpr creation, Set<Node> visiting) {
            boolean copy = COPYING_COLLECTIONS.contains(creation.getType().getNameAsString())
                    && creation.getArguments().size() == 1 && creation.getAnonymousClassBody().isEmpty();
            return copy ? originOf(creation.getArgument(0), visiting) : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(LambdaExpr lambda, Set<Node> visiting) {
            return ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(MethodCallExpr call, Set<Node> visiting) {
            String name = call.getNameAsString();
            Optional<Expression> scope = call.getScope();
            if (scope.isEmpty() || scope.get() instanceof ThisExpr) {
                return ValueOrigin.other();
            }
            String qualified = withoutJdkPackage(scope.get().toString()) + "." + name;
            if (WRAPPING_STATICS.contains(qualified)) {
                return joined(call.getArguments(), visiting);
            }
            if (IDEMPOTENT_STATICS.contains(qualified)) {
                ValueOrigin origin = joined(call.getArguments(), visiting);
                boolean allOwn = call.getArguments().stream().allMatch(argument -> originOf(argument, visiting).isOwnState());
                return allOwn ? origin : ValueOrigin.other();
            }
            Optional<ValueOrigin> supplied = suppliedBy(scope.get(), name, visiting);
            if (supplied.isPresent()) {
                return supplied.get();
            }
            if (name.equals("negate") && call.getArguments().isEmpty() && scope.get() instanceof MethodCallExpr inner
                    && inner.getNameAsString().equals("negate") && inner.getArguments().isEmpty()) {
                return inner.getScope().map(value -> originOf(value, visiting)).orElse(ValueOrigin.other());
            }
            ValueOrigin receiver = originOf(scope.get(), visiting);
            if (!receiver.isOwnState()) {
                return ValueOrigin.other();
            }
            if (NEUTRAL_MESSAGES.contains(name) && call.getArguments().stream()
                    .allMatch(argument -> originOf(argument, visiting).isFiller() || originOf(argument, visiting).isOwnState())) {
                return name.equals("orElse") ? receiver.joinedWith(originOf(call.getArgument(0), visiting)) : receiver;
            }
            if (call.getArguments().size() == 1 && (ZERO_ARGUMENT.contains(name) && names(call.getArgument(0), "ZERO")
                    || ONE_ARGUMENT.contains(name) && names(call.getArgument(0), "ONE")
                    || name.equals("substring") && isNeutralLiteral(call.getArgument(0), "0")
                    || name.equals("concat") && isNeutralLiteral(call.getArgument(0), "\"\""))) {
                return receiver;
            }
            if (name.equals("collect") && call.getArguments().size() == 1
                    && call.getArgument(0) instanceof MethodCallExpr collector && COLLECTING.contains(withoutJdkPackage(
                            collector.getScope().map(Expression::toString).orElse("")) + "." + collector.getNameAsString())) {
                return receiver;
            }
            return ValueOrigin.other();
        }

        /** {@code s.get()} de una variable local {@code Supplier<T> s = () -> f}: lo que devuelve la lambda. */
        private Optional<ValueOrigin> suppliedBy(Expression scope, String name, Set<Node> visiting) {
            if (!SUPPLYING.contains(name) || !(scope instanceof NameExpr supplier)) {
                return Optional.empty();
            }
            return method.findAll(VariableDeclarator.class,
                            variable -> variable.getNameAsString().equals(supplier.getNameAsString())).stream().findFirst()
                    .flatMap(VariableDeclarator::getInitializer)
                    .filter(LambdaExpr.class::isInstance).map(LambdaExpr.class::cast)
                    .filter(lambda -> lambda.getParameters().isEmpty())
                    .flatMap(LambdaExpr::getExpressionBody)
                    .map(body -> originOf(body, visiting));
        }
    }

    /** Un elemento devuelto desde un {@code for} que lo eligió con una condición es una búsqueda, no un getter. */
    private boolean isChosenInLoop(ReturnStmt returned) {
        return returned.findAncestor(IfStmt.class).filter(method::isAncestorOf).filter(this::insideLoop).isPresent();
    }

    /** Si el nodo está dentro de un ciclo del método. */
    private boolean insideLoop(Node node) {
        Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            Node current = ancestor.get();
            if (current instanceof ForStmt || current instanceof ForEachStmt || current instanceof WhileStmt
                    || current instanceof DoStmt) {
                return true;
            }
            ancestor = current.getParentNode();
        }
        return false;
    }
}
