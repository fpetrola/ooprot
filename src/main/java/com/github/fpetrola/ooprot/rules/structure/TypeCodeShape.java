package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.LongStream;
import java.util.OptionalLong;
import java.util.Set;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.type.PrimitiveType;
import com.github.javaparser.ast.type.Type;

/**
 * El reconocedor de un código de tipo ordinal (E-095), compartido por la regla {@code TYPE_CODE} y por el refactoring
 * {@code replaceTypeCodeWithState} (Fase 9b, paso 1): un value object (no enum) cuyo único dato es un entero
 * ({@code byte}, {@code short}, {@code int}, {@code long} o {@code char}); que se instancia solo en sus propias
 * constantes {@code static final} (al menos dos), así que el conjunto de valores es cerrado; y en el que alguna
 * operación (no la igualdad ni el constructor) compara el código por igualdad consigo mismo o con un literal, lo ordena
 * contra un literal o ramifica con un {@code switch} sobre él. No lo es si el entero es una cantidad (entra en
 * aritmética con algo que no es el código ni un literal, E-096). Determinístico; la regla y el refactoring ven lo mismo.
 */
public final class TypeCodeShape {

    private static final Set<String> INTEGRAL = Set.of("byte", "short", "int", "long", "char");
    /** T7 (Fase 9b, paso 9): el código como {@code Integer}. */
    private static final Set<String> BOXED = Set.of("Integer", "java.lang.Integer");
    private static final Set<String> EQUALITY_PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0", "compareTo/1");
    private static final Set<BinaryExpr.Operator> COMPARING = Set.of(BinaryExpr.Operator.EQUALS,
            BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
            BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS);
    private static final Set<BinaryExpr.Operator> ARITHMETIC = Set.of(BinaryExpr.Operator.PLUS,
            BinaryExpr.Operator.MINUS, BinaryExpr.Operator.MULTIPLY, BinaryExpr.Operator.DIVIDE,
            BinaryExpr.Operator.REMAINDER);

    private final String typeName;
    private final String codeField;
    private final Map<String, Expression> constantArguments;
    private final Map<String, String> comparisons;

    private TypeCodeShape(String typeName, String codeField, Map<String, Expression> constantArguments,
            Map<String, String> comparisons) {
        this.typeName = typeName;
        this.codeField = codeField;
        this.constantArguments = Collections.unmodifiableMap(new LinkedHashMap<>(constantArguments));
        this.comparisons = Collections.unmodifiableMap(new LinkedHashMap<>(comparisons));
    }

    /** La forma de código de tipo del tipo declarado, o vacío si no es un código de tipo. */
    public static Optional<TypeCodeShape> of(TypeDeclaration<?> declared) {
        if (declared.isEnumDeclaration() || new DeclaredStereotype(declared).stereotype() != Stereotype.VALUE_OBJECT) {
            return Optional.empty();
        }
        Optional<String> code = onlyIntegralField(declared);
        if (code.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Expression> constants = constants(declared);
        if (constants.size() < 2 || instantiatedOutsideItsConstants(declared)) {
            return Optional.empty();
        }
        Map<String, String> comparisons = comparisons(declared, code.get());
        if (comparisons.isEmpty() || isQuantity(declared, code.get())) {
            return Optional.empty();
        }
        return Optional.of(new TypeCodeShape(declared.getNameAsString(), code.get(), constants, comparisons));
    }

    /**
     * Por qué el tipo no es un código de tipo, o vacío si lo es: la primera condición de {@link #of} que no se cumple,
     * con la expresión que la rompe cuando la hay (revisión de los pasos 1 a 7 de la 9b: el rechazo lo nombra).
     */
    public static Optional<String> whyNot(TypeDeclaration<?> declared) {
        if (declared.isEnumDeclaration()) {
            return Optional.of("es un enum");
        }
        if (new DeclaredStereotype(declared).stereotype() != Stereotype.VALUE_OBJECT) {
            return Optional.of("no es un value object (le falta la igualdad por valor o tiene estado mutable)");
        }
        Optional<String> code = onlyIntegralField(declared);
        if (code.isEmpty()) {
            return Optional.of("su único dato no es un entero");
        }
        if (constants(declared).size() < 2) {
            return Optional.of("no tiene al menos dos constantes static final de su propio tipo");
        }
        if (instantiatedOutsideItsConstants(declared)) {
            return Optional.of("se construye fuera de sus constantes: el conjunto de valores no es cerrado");
        }
        if (comparisons(declared, code.get()).isEmpty()) {
            return Optional.of("ninguna operación compara el código consigo mismo o con un literal");
        }
        return quantityUse(declared, code.get()).map(use -> "el código entra en aritmética con algo que no es el código"
                + " ni un literal entero, como una cantidad (E-096): " + use);
    }

    /** El nombre simple del value object. */
    public String typeName() {
        return typeName;
    }

    /** El nombre del único dato, el código. */
    public String codeField() {
        return codeField;
    }

    /** Los nombres de las constantes, en el orden en que se declaran. */
    public List<String> constants() {
        return List.copyOf(constantArguments.keySet());
    }

    /**
     * El argumento con que cada constante construye el código ({@code new EstadoEnvio(2)} da {@code 2}), sin plegar;
     * {@code null} como texto si la construcción no tiene exactamente un argumento.
     */
    public Map<String, Expression> constantArguments() {
        return constantArguments;
    }

    /** Cada comparación o {@code switch} sobre el código en una operación, con el método donde está. */
    public Map<String, String> comparisons() {
        return comparisons;
    }

    /** El nombre del único dato de instancia, si es un entero. */
    private static Optional<String> onlyIntegralField(TypeDeclaration<?> declared) {
        List<String> names = new ArrayList<>();
        List<Type> types = new ArrayList<>();
        if (declared instanceof RecordDeclaration record) {
            for (Parameter component : record.getParameters()) {
                names.add(component.getNameAsString());
                types.add(component.getType());
            }
        }
        for (FieldDeclaration field : declared.getFields()) {
            if (!field.isStatic()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    names.add(variable.getNameAsString());
                    types.add(variable.getType());
                }
            }
        }
        if (names.size() != 1 || !(types.getFirst() instanceof PrimitiveType primitive
                && INTEGRAL.contains(primitive.asString()) || BOXED.contains(types.getFirst().asString()))) {
            return Optional.empty();
        }
        return Optional.of(names.getFirst());
    }

    /**
     * Las constantes {@code static final} del propio tipo que se inicializan con {@code new Tipo(...)}, con el argumento
     * de la construcción ({@code NullLiteralExpr} si no tiene exactamente uno).
     */
    private static Map<String, Expression> constants(TypeDeclaration<?> declared) {
        Map<String, Expression> constants = new LinkedHashMap<>();
        for (FieldDeclaration field : declared.getFields()) {
            if (field.isStatic() && field.isFinal()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    Expression initializer = variable.getInitializer().orElse(null);
                    if (isOwnCreation(declared, initializer)) {
                        ObjectCreationExpr creation = initializer.asObjectCreationExpr();
                        constants.put(variable.getNameAsString(), creation.getArguments().size() == 1
                                ? creation.getArgument(0) : new NullLiteralExpr());
                    }
                }
            }
        }
        return constants;
    }

    private static boolean instantiatedOutsideItsConstants(TypeDeclaration<?> declared) {
        Optional<String> code = onlyIntegralField(declared);
        return declared.findAll(ObjectCreationExpr.class).stream()
                .filter(creation -> isOwnCreation(declared, creation))
                .anyMatch(creation -> !isConstantInitializer(declared, creation)
                        && !(code.isPresent() && fromOwnCode(creation, code.get())));
    }

    /**
     * T12 (Fase 9b, paso 9; acotado en D-121): un {@code new} propio cuyo único argumento sale solo del código propio y
     * de literales enteros con {@code +} o {@code -} no abre el conjunto si es una copia ({@code new EstadoEnvio(etapa)})
     * o si el código tiene un tope ({@link #bound}, {@code new EstadoEnvio(this.etapa + 1)} con {@code etapa <= 3} o con
     * {@code if (etapa == 3) throw ...} antes):
     * construye otro caso a partir del caso propio, y el refactoring lo pliega a la constante de ese código o lo rechaza
     * con {@code CODE_WITHOUT_CASE}. Sin tope ({@code Piso.arriba}, {@code Intentos.otro}), o con el código de otra
     * instancia, un parámetro u otra operación ({@code Cantidad.sumar}: {@code valor + otra.valor}), el conjunto sigue
     * abierto.
     */
    private static boolean fromOwnCode(ObjectCreationExpr creation, String code) {
        if (creation.getArguments().size() != 1) {
            return false;
        }
        Optional<MethodDeclaration> method = creation.findAncestor(MethodDeclaration.class);
        if (method.isEmpty() || shadows(method.get(), code)) {
            return false;
        }
        Expression argument = creation.getArgument(0);
        if (isOwnCodeReference(unwrapped(argument), code)) {
            return true;
        }
        if (!isOwnCodeArithmetic(argument, code)
                || argument.findFirst(Expression.class, found -> isOwnCodeReference(found, code)).isEmpty()) {
            return false;
        }
        OptionalInt step = step(argument, code);
        boolean up = step.isEmpty() || step.getAsInt() > 0;
        boolean down = step.isEmpty() || step.getAsInt() < 0;
        if (!(method.get().getParentNode().orElse(null) instanceof TypeDeclaration<?> declared)) {
            return false;
        }
        List<Long> values = constantValues(declared);
        if (values.isEmpty()) {
            return false;
        }
        OptionalLong top = up ? bound(method.get(), code, true) : OptionalLong.of(java.util.Collections.max(values));
        OptionalLong floor = down ? bound(method.get(), code, false) : OptionalLong.of(java.util.Collections.min(values));
        return top.isPresent() && floor.isPresent() && covers(values, floor.getAsLong(), top.getAsLong());
    }

    /**
     * Las constantes cubren el rango alcanzable: una por cada valor entre el piso y el tope, y ninguna afuera
     * (decisión del usuario que ajusta D-121, D-122). {@code EstadoEnvio} (0..3 con cuatro constantes) es un código de
     * tipo; {@code Progreso} (0..100 con {@code NADA} y {@code COMPLETO}) o {@code Intentos} (0..3 con {@code NINGUNO} y
     * {@code MAXIMO}) son escalas: construyen valores que no son constantes.
     */
    private static boolean covers(List<Long> values, long floor, long top) {
        if (top < floor || top - floor > MAX_RANGE || values.stream().anyMatch(value -> value < floor || value > top)) {
            return false;
        }
        for (long value = floor; value <= top; value++) {
            if (!values.contains(value)) {
                return false;
            }
        }
        return true;
    }

    private static final long MAX_RANGE = 256;

    /** Los valores de las constantes, o vacío si alguna no es un literal entero. */
    private static List<Long> constantValues(TypeDeclaration<?> declared) {
        List<Long> values = new ArrayList<>();
        for (Expression argument : constants(declared).values()) {
            OptionalLong value = literalValue(argument);
            if (value.isEmpty()) {
                return List.of();
            }
            values.add(value.getAsLong());
        }
        return values;
    }

    private static OptionalLong literalValue(Expression expression) {
        Expression value = unwrapped(expression);
        boolean negative = value instanceof com.github.javaparser.ast.expr.UnaryExpr unary
                && unary.getOperator() == com.github.javaparser.ast.expr.UnaryExpr.Operator.MINUS;
        if (negative) {
            value = unwrapped(((com.github.javaparser.ast.expr.UnaryExpr) value).getExpression());
        }
        if (!value.isIntegerLiteralExpr()) {
            return OptionalLong.empty();
        }
        try {
            long parsed = Long.parseLong(value.asIntegerLiteralExpr().getValue().replace("_", ""));
            return OptionalLong.of(negative ? -parsed : parsed);
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }

    /**
     * Cuánto suma al código una expresión {@code codigo ± literales}, o vacío si el código aparece más de una vez o
     * restado ({@code 3 - etapa}).
     */
    private static OptionalInt step(Expression expression, String code) {
        int[] references = {0};
        long sum = sum(expression, code, 1, references);
        return references[0] == 1 && sum != Long.MIN_VALUE ? OptionalInt.of((int) sum) : OptionalInt.empty();
    }

    private static long sum(Expression expression, String code, int sign, int[] references) {
        return switch (expression) {
            case EnclosedExpr enclosed -> sum(enclosed.getInner(), code, sign, references);
            case BinaryExpr binary -> {
                long left = sum(binary.getLeft(), code, sign, references);
                long right = sum(binary.getRight(), code, binary.getOperator() == BinaryExpr.Operator.MINUS ? -sign : sign,
                        references);
                yield left == Long.MIN_VALUE || right == Long.MIN_VALUE ? Long.MIN_VALUE : left + right;
            }
            default -> {
                if (isOwnCodeReference(expression, code)) {
                    references[0] += sign > 0 ? 1 : 2;
                    yield 0;
                }
                try {
                    yield sign * Long.parseLong(expression.asIntegerLiteralExpr().getValue().replace("_", ""));
                } catch (RuntimeException e) {
                    yield Long.MIN_VALUE;
                }
            }
        };
    }

    /**
     * Si el código tiene una cota en esa dirección ({@code upper}: un tope; si no, un piso) donde se construye: una
     * invariante de un constructor o una guarda que lanza en el mismo método ({@code if (!(etapa <= 3)) throw ...},
     * {@code if (etapa > 3) throw ...}, {@code if (etapa == 3) throw ...}). Sin cota, {@code new X(codigo + 1)} es un
     * contador o una escala abierta ({@code Piso.arriba}, {@code Intentos.otro}), no otro caso de un conjunto cerrado
     * (D-121, decisión del usuario).
     */
    private static OptionalLong bound(MethodDeclaration method, String code, boolean upper) {
        List<com.github.javaparser.ast.stmt.IfStmt> guards = new ArrayList<>(
                method.findAll(com.github.javaparser.ast.stmt.IfStmt.class));
        Optional<Node> type = method.getParentNode();
        type.ifPresent(found -> {
            found.findAll(com.github.javaparser.ast.body.ConstructorDeclaration.class).forEach(constructor ->
                    guards.addAll(constructor.findAll(com.github.javaparser.ast.stmt.IfStmt.class)));
            found.findAll(com.github.javaparser.ast.body.CompactConstructorDeclaration.class).forEach(constructor ->
                    guards.addAll(constructor.findAll(com.github.javaparser.ast.stmt.IfStmt.class)));
        });
        Map<String, Expression> constants = method.getParentNode().filter(TypeDeclaration.class::isInstance)
                .map(found -> constants((TypeDeclaration<?>) found)).orElse(Map.of());
        List<OptionalLong> found = new ArrayList<>();
        for (com.github.javaparser.ast.stmt.IfStmt guard : guards) {
            if (!throwsOnly(guard.getThenStmt())) {
                continue;
            }
            Expression condition = unwrapped(guard.getCondition());
            boolean holds = condition instanceof com.github.javaparser.ast.expr.UnaryExpr not
                    && not.getOperator() == com.github.javaparser.ast.expr.UnaryExpr.Operator.LOGICAL_COMPLEMENT;
            Expression inner = holds ? unwrapped(((com.github.javaparser.ast.expr.UnaryExpr) condition).getExpression())
                    : condition;
            // Lo que tiene que cumplirse se parte por &&; lo que lanza, por || (invariante junta, D-122).
            for (Expression part : parts(inner, holds ? BinaryExpr.Operator.AND : BinaryExpr.Operator.OR)) {
                found.add(limit(part, code, upper, holds, constants));
            }
        }
        LongStream limits = found.stream().filter(OptionalLong::isPresent).mapToLong(OptionalLong::getAsLong);
        return upper ? limits.min() : limits.max();
    }

    private static List<Expression> parts(Expression expression, BinaryExpr.Operator operator) {
        Expression value = unwrapped(expression);
        if (value instanceof BinaryExpr binary && binary.getOperator() == operator) {
            List<Expression> all = new ArrayList<>(parts(binary.getLeft(), operator));
            all.addAll(parts(binary.getRight(), operator));
            return all;
        }
        return List.of(value);
    }

    private static boolean throwsOnly(com.github.javaparser.ast.stmt.Statement statement) {
        return statement.isThrowStmt() || statement.isBlockStmt() && statement.asBlockStmt().getStatements().size() == 1
                && statement.asBlockStmt().getStatement(0).isThrowStmt();
    }

    /**
     * El valor de la cota en esa dirección que da una condición con el código y un literal. {@code holds}: la condición
     * tiene que cumplirse ({@code codigo <= 3}: tope 3; {@code codigo < 3}: tope 2); si no, es la que lanza
     * ({@code codigo > 3} o {@code codigo == 3}: tope 3, para quien sube desde ahí; {@code codigo >= 3}: tope 2).
     */
    private static OptionalLong limit(Expression condition, String code, boolean upper, boolean holds,
            Map<String, Expression> constants) {
        if (!(condition instanceof BinaryExpr binary)) {
            return OptionalLong.empty();
        }
        boolean codeLeft = isOwnCodeReference(unwrapped(binary.getLeft()), code);
        boolean codeRight = isOwnCodeReference(unwrapped(binary.getRight()), code);
        OptionalLong literal = boundValue(codeLeft ? binary.getRight() : binary.getLeft(), code, constants);
        if (codeLeft == codeRight || literal.isEmpty()) {
            return OptionalLong.empty();
        }
        long value = literal.getAsLong();
        BinaryExpr.Operator operator = codeLeft ? binary.getOperator() : flipped(binary.getOperator());
        if (!holds) {
            operator = switch (operator) {
                case GREATER -> BinaryExpr.Operator.LESS_EQUALS;
                case GREATER_EQUALS -> BinaryExpr.Operator.LESS;
                case LESS -> BinaryExpr.Operator.GREATER_EQUALS;
                case LESS_EQUALS -> BinaryExpr.Operator.GREATER;
                case EQUALS -> upper ? BinaryExpr.Operator.LESS_EQUALS : BinaryExpr.Operator.GREATER_EQUALS;
                default -> operator;
            };
        }
        return switch (operator) {
            case LESS_EQUALS -> upper ? OptionalLong.of(value) : OptionalLong.empty();
            case LESS -> upper ? OptionalLong.of(value - 1) : OptionalLong.empty();
            case GREATER_EQUALS -> upper ? OptionalLong.empty() : OptionalLong.of(value);
            case GREATER -> upper ? OptionalLong.empty() : OptionalLong.of(value + 1);
            default -> OptionalLong.empty();
        };
    }

    /** Un literal entero, o el código de una constante del tipo ({@code ENTREGADO.etapa}, D-122). */
    private static OptionalLong boundValue(Expression expression, String code, Map<String, Expression> constants) {
        Expression value = unwrapped(expression);
        if (value instanceof FieldAccessExpr access && access.getNameAsString().equals(code)
                && access.getScope() instanceof NameExpr constant && constants.containsKey(constant.getNameAsString())) {
            return literalValue(constants.get(constant.getNameAsString()));
        }
        return literalValue(value);
    }

    private static BinaryExpr.Operator flipped(BinaryExpr.Operator operator) {
        return switch (operator) {
            case LESS -> BinaryExpr.Operator.GREATER;
            case LESS_EQUALS -> BinaryExpr.Operator.GREATER_EQUALS;
            case GREATER -> BinaryExpr.Operator.LESS;
            case GREATER_EQUALS -> BinaryExpr.Operator.LESS_EQUALS;
            default -> operator;
        };
    }

    private static Expression unwrapped(Expression expression) {
        Expression value = expression;
        while (value.isEnclosedExpr()) {
            value = value.asEnclosedExpr().getInner();
        }
        return value;
    }

    private static boolean isOwnCodeArithmetic(Expression expression, String code) {
        return switch (expression) {
            case EnclosedExpr enclosed -> isOwnCodeArithmetic(enclosed.getInner(), code);
            case BinaryExpr binary -> (binary.getOperator() == BinaryExpr.Operator.PLUS
                    || binary.getOperator() == BinaryExpr.Operator.MINUS)
                    && isOwnCodeArithmetic(binary.getLeft(), code) && isOwnCodeArithmetic(binary.getRight(), code);
            default -> isOwnCodeReference(expression, code) || isIntegralLiteral(expression);
        };
    }

    private static boolean isOwnCodeReference(Expression expression, String code) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(code)
                || expression instanceof FieldAccessExpr access && access.getScope().isThisExpr()
                        && access.getNameAsString().equals(code);
    }

    private static boolean isConstantInitializer(TypeDeclaration<?> declared, ObjectCreationExpr creation) {
        return creation.getParentNode().filter(VariableDeclarator.class::isInstance)
                .flatMap(Node::getParentNode).filter(FieldDeclaration.class::isInstance).map(FieldDeclaration.class::cast)
                .filter(field -> field.isStatic() && field.isFinal() && field.getParentNode().orElse(null) == declared)
                .isPresent();
    }

    private static boolean isOwnCreation(TypeDeclaration<?> declared, Expression expression) {
        return expression instanceof ObjectCreationExpr creation && creation.getAnonymousClassBody().isEmpty()
                && creation.getType().getNameAsString().equals(declared.getNameAsString());
    }

    /** Cada comparación o {@code switch} sobre el código en una operación, con el método donde está. */
    private static Map<String, String> comparisons(TypeDeclaration<?> declared, String code) {
        Map<String, String> found = new LinkedHashMap<>();
        for (MethodDeclaration method : declared.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (EQUALITY_PROTOCOL.contains(signature) || shadows(method, code)) {
                continue;
            }
            for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
                if (comparesTheCode(binary, code)) {
                    found.putIfAbsent(binary.toString(), method.getNameAsString());
                }
            }
            for (SwitchStmt switchStmt : method.findAll(SwitchStmt.class)) {
                if (isCode(switchStmt.getSelector(), code)) {
                    found.putIfAbsent("switch (" + switchStmt.getSelector() + ")", method.getNameAsString());
                }
            }
            for (SwitchExpr switchExpr : method.findAll(SwitchExpr.class)) {
                if (isCode(switchExpr.getSelector(), code)) {
                    found.putIfAbsent("switch (" + switchExpr.getSelector() + ")", method.getNameAsString());
                }
            }
        }
        return found;
    }

    /**
     * La igualdad del código con el código o con un literal ({@code siguiente.etapa == etapa + 1}, {@code etapa == 3}),
     * o el orden del código contra un literal ({@code etapa >= 2}). El orden entre dos códigos sin literales
     * ({@code nivel > otra.nivel}) es una escala ordenada: no cuenta.
     */
    private static boolean comparesTheCode(BinaryExpr binary, String code) {
        if (comparesWithIntegerCompare(binary, code)) {
            return true;
        }
        if (!COMPARING.contains(binary.getOperator()) || !isCodeOrLiteral(binary.getLeft(), code)
                || !isCodeOrLiteral(binary.getRight(), code)
                || !(isCode(binary.getLeft(), code) || isCode(binary.getRight(), code))) {
            return false;
        }
        boolean equality = binary.getOperator() == BinaryExpr.Operator.EQUALS
                || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS;
        return equality || hasLiteral(binary.getLeft()) || hasLiteral(binary.getRight());
    }

    /**
     * T13 (Fase 9b, paso 9): {@code Integer.compare(a, b) == 0} o {@code != 0}, con los dos argumentos código o literal y
     * al menos uno código: la igualdad del código escrita con otra forma.
     */
    private static boolean comparesWithIntegerCompare(BinaryExpr binary, String code) {
        if (binary.getOperator() != BinaryExpr.Operator.EQUALS && binary.getOperator() != BinaryExpr.Operator.NOT_EQUALS) {
            return false;
        }
        Expression call = isZero(binary.getRight()) ? binary.getLeft() : isZero(binary.getLeft()) ? binary.getRight() : null;
        while (call instanceof EnclosedExpr enclosed) {
            call = enclosed.getInner();
        }
        return call instanceof MethodCallExpr compare && compare.getNameAsString().equals("compare")
                && compare.getScope().filter(scope -> scope.toString().equals("Integer")
                        || scope.toString().equals("java.lang.Integer")).isPresent()
                && compare.getArguments().size() == 2
                && isCodeOrLiteral(compare.getArgument(0), code) && isCodeOrLiteral(compare.getArgument(1), code)
                && (isCode(compare.getArgument(0), code) || isCode(compare.getArgument(1), code));
    }

    private static boolean isZero(Expression expression) {
        return expression instanceof IntegerLiteralExpr literal && literal.getValue().equals("0");
    }

    private static boolean hasLiteral(Expression expression) {
        return isIntegralLiteral(expression) || expression.findFirst(Expression.class, TypeCodeShape::isIntegralLiteral).isPresent();
    }

    /**
     * El código es una cantidad (E-096): en algún método que no es de igualdad entra en aritmética con algo que no es
     * el código ni un literal ({@code importe * porcentaje / 100}).
     */
    private static boolean isQuantity(TypeDeclaration<?> declared, String code) {
        return quantityUse(declared, code).isPresent();
    }

    /** La primera expresión aritmética que usa el código como cantidad, con su método. */
    private static Optional<String> quantityUse(TypeDeclaration<?> declared, String code) {
        for (MethodDeclaration method : declared.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (EQUALITY_PROTOCOL.contains(signature) || shadows(method, code)) {
                continue;
            }
            for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
                if (ARITHMETIC.contains(binary.getOperator())
                        && (isCode(binary.getLeft(), code) && !isCodeOrLiteral(binary.getRight(), code)
                                || isCode(binary.getRight(), code) && !isCodeOrLiteral(binary.getLeft(), code))) {
                    return Optional.of(binary + " en " + method.getNameAsString());
                }
            }
        }
        return Optional.empty();
    }

    private static boolean shadows(MethodDeclaration method, String code) {
        return method.getParameters().stream().anyMatch(parameter -> parameter.getNameAsString().equals(code))
                || method.findAll(VariableDeclarator.class).stream().anyMatch(local -> local.getNameAsString().equals(code));
    }

    /** El código (de este objeto o de otro del tipo), entre paréntesis, negado u operado con otro código o un literal. */
    private static boolean isCode(Expression expression, String code) {
        return switch (expression) {
            case NameExpr name -> name.getNameAsString().equals(code);
            case FieldAccessExpr access -> access.getNameAsString().equals(code);
            case MethodCallExpr call -> call.getNameAsString().equals(code) && call.getArguments().isEmpty();
            case EnclosedExpr enclosed -> isCode(enclosed.getInner(), code);
            case UnaryExpr unary -> isCode(unary.getExpression(), code);
            case BinaryExpr binary -> ARITHMETIC.contains(binary.getOperator())
                    && isCodeOrLiteral(binary.getLeft(), code) && isCodeOrLiteral(binary.getRight(), code)
                    && (isCode(binary.getLeft(), code) || isCode(binary.getRight(), code));
            default -> false;
        };
    }

    private static boolean isCodeOrLiteral(Expression expression, String code) {
        return isCode(expression, code) || isIntegralLiteral(expression);
    }

    private static boolean isIntegralLiteral(Expression expression) {
        return switch (expression) {
            case IntegerLiteralExpr ignored -> true;
            case LongLiteralExpr ignored -> true;
            case CharLiteralExpr ignored -> true;
            case EnclosedExpr enclosed -> isIntegralLiteral(enclosed.getInner());
            case UnaryExpr unary -> isIntegralLiteral(unary.getExpression());
            default -> false;
        };
    }
}
