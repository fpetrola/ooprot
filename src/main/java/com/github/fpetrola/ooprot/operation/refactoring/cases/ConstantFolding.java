package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.Optional;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.YieldStmt;

/**
 * El plegado de constantes de la especialización (9b.2), sobre un nodo cuyos hijos ya están plegados: {@code !},
 * {@code &&} y {@code ||} (con un lado desconocido, si el literal decide: {@code false && x} es {@code false},
 * {@code true && x} es {@code x}), comparaciones y aritmética entre literales {@code int} (y caracteres, que se
 * promueven a {@code int}) cuando el resultado entra en un {@code int}, paréntesis
 * alrededor de un literal, ternarios y {@code switch} de expresión con selector literal. Nada más: lo que no está en la
 * lista queda como está (el evaluador no crece a intérprete, riesgo de 9b.11). Con un literal {@code long} o con
 * desborde no se pliega: el tipo de Java de la expresión no cambia (revisión de los pasos 1 a 7).
 */
public final class ConstantFolding {

    private ConstantFolding() {
    }

    /** La expresión plegada, o la misma si no se puede plegar. */
    public static Expression fold(Expression expression) {
        return switch (expression) {
            case EnclosedExpr enclosed when enclosed.getInner() instanceof LiteralExpr -> enclosed.getInner();
            case UnaryExpr unary -> unary(unary).orElse(expression);
            case BinaryExpr binary -> binary(binary).orElse(expression);
            case ConditionalExpr conditional -> booleanValue(conditional.getCondition())
                    .map(value -> value ? conditional.getThenExpr() : conditional.getElseExpr()).orElse(expression);
            case SwitchExpr switchExpr -> chosenEntry(switchExpr.getSelector(), switchExpr.getEntries())
                    .flatMap(ConstantFolding::valueOfEntry).orElse(expression);
            case MethodCallExpr call -> integerCompare(call).orElse(expression);
            default -> expression;
        };
    }

    /**
     * {@code Integer.compare(a, b)} entre dos literales {@code int} o {@code char} (T13, Fase 9b paso 9): {@code -1},
     * {@code 0} o {@code 1}, lo mismo que devuelve el JDK.
     */
    private static Optional<Expression> integerCompare(MethodCallExpr call) {
        boolean integer = call.getScope().filter(scope -> scope.toString().equals("Integer")
                || scope.toString().equals("java.lang.Integer")).isPresent();
        if (!integer || !call.getNameAsString().equals("compare") || call.getArguments().size() != 2
                || !isIntOrChar(call.getArgument(0)) || !isIntOrChar(call.getArgument(1))) {
            return Optional.empty();
        }
        long one = integralValue(call.getArgument(0)).orElseThrow();
        long other = integralValue(call.getArgument(1)).orElseThrow();
        return Optional.of(integralLiteral(Long.compare(one, other)));
    }

    private static boolean isIntOrChar(Expression expression) {
        return (expression instanceof IntegerLiteralExpr || expression instanceof CharLiteralExpr)
                && integralValue(expression).isPresent();
    }

    /** El valor de un literal booleano. */
    public static Optional<Boolean> booleanValue(Expression expression) {
        return expression instanceof BooleanLiteralExpr literal ? Optional.of(literal.getValue()) : Optional.empty();
    }

    /** El valor de un literal entero, largo o de carácter. */
    public static Optional<Long> integralValue(Expression expression) {
        try {
            return switch (expression) {
                case IntegerLiteralExpr literal -> Optional.of(literal.asNumber().longValue());
                case LongLiteralExpr literal -> Optional.of(literal.asNumber().longValue());
                case CharLiteralExpr literal -> Optional.of((long) literal.asChar());
                default -> Optional.empty();
            };
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** El literal entero (o largo, si no entra en un {@code int}) de un valor. */
    public static Expression integralLiteral(long value) {
        return value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE ? new IntegerLiteralExpr(String.valueOf(value))
                : new LongLiteralExpr(value + "L");
    }

    /**
     * La entrada de un {@code switch} con selector literal que se elige: la que tiene una etiqueta igual al selector, o
     * {@code default}. Vacío si el selector o alguna etiqueta no es un literal, o si una etiqueta es un patrón; un
     * {@code Optional} con {@code null} dentro no existe: sin coincidencia ni {@code default}, la respuesta es la
     * entrada vacía {@link #NO_ENTRY}.
     */
    static Optional<SwitchEntry> chosenEntry(Expression selector, Iterable<SwitchEntry> entries) {
        if (CaseMark.isMarked(selector)) {
            return chosenCase(CaseMark.of(selector).orElseThrow(), entries);
        }
        Optional<Object> value = literalValue(selector);
        if (value.isEmpty()) {
            return Optional.empty();
        }
        SwitchEntry fallback = NO_ENTRY;
        for (SwitchEntry entry : entries) {
            if (entry.getGuard().isPresent()) {
                return Optional.empty();
            }
            if (entry.isDefault() || entry.getLabels().isEmpty()) {
                fallback = entry;
            }
            for (Expression label : entry.getLabels()) {
                Optional<Object> labelValue = literalValue(label);
                if (labelValue.isEmpty()) {
                    return Optional.empty();
                }
                if (labelValue.get().equals(value.get())) {
                    return Optional.of(entry);
                }
            }
        }
        return Optional.of(fallback);
    }

    /**
     * La entrada de un {@code switch} sobre un caso conocido de un enum (forma B, Fase 9b paso 10): la que nombra la
     * constante ({@code case A}, o {@code case Estado.A}), o {@code default}. Vacío si alguna etiqueta no es el nombre de
     * una constante (un patrón, una guarda).
     */
    private static Optional<SwitchEntry> chosenCase(String caseName, Iterable<SwitchEntry> entries) {
        SwitchEntry fallback = NO_ENTRY;
        for (SwitchEntry entry : entries) {
            if (entry.getGuard().isPresent()) {
                return Optional.empty();
            }
            if (entry.isDefault() || entry.getLabels().isEmpty()) {
                fallback = entry;
            }
            for (Expression label : entry.getLabels()) {
                String name = label instanceof NameExpr simple ? simple.getNameAsString()
                        : label instanceof FieldAccessExpr qualified ? qualified.getNameAsString() : null;
                if (name == null) {
                    return Optional.empty();
                }
                if (name.equals(caseName)) {
                    return Optional.of(entry);
                }
            }
        }
        return Optional.of(fallback);
    }

    /** La entrada que representa "ninguna": un {@code switch} sin coincidencia ni {@code default}. */
    static final SwitchEntry NO_ENTRY = new SwitchEntry();

    private static Optional<Object> literalValue(Expression expression) {
        if (expression instanceof StringLiteralExpr literal) {
            return Optional.of(literal.getValue());
        }
        return integralValue(expression).map(Object.class::cast);
    }

    /** La expresión que da una entrada de un {@code switch} de expresión: la de la flecha, o el único {@code yield}. */
    private static Optional<Expression> valueOfEntry(SwitchEntry entry) {
        if (entry == NO_ENTRY) {
            return Optional.empty();
        }
        if (entry.getType() == SwitchEntry.Type.EXPRESSION && entry.getStatements().size() == 1
                && entry.getStatement(0).isExpressionStmt()) {
            return Optional.of(entry.getStatement(0).asExpressionStmt().getExpression());
        }
        if (entry.getType() == SwitchEntry.Type.BLOCK && entry.getStatements().size() == 1
                && entry.getStatement(0).isBlockStmt()) {
            var statements = entry.getStatement(0).asBlockStmt().getStatements();
            if (statements.size() == 1 && statements.get(0) instanceof YieldStmt yield) {
                return Optional.of(yield.getExpression());
            }
        }
        return Optional.empty();
    }

    /** La sentencia {@code throw} de la entrada elegida, si la entrada de un {@code switch} de expresión lanza. */
    static Optional<Statement> thrownBy(SwitchExpr switchExpr) {
        return chosenEntry(switchExpr.getSelector(), switchExpr.getEntries())
                .filter(entry -> entry != NO_ENTRY && entry.getType() == SwitchEntry.Type.THROWS_STATEMENT
                        && entry.getStatements().size() == 1)
                .map(entry -> entry.getStatement(0));
    }

    /** El valor de un literal {@code int} o de carácter (los dos son {@code int} en la aritmética de Java). */
    static Optional<Integer> intValue(Expression expression) {
        try {
            return switch (expression) {
                case IntegerLiteralExpr literal when literal.asNumber() instanceof Integer value -> Optional.of(value);
                case CharLiteralExpr literal -> Optional.of((int) literal.asChar());
                default -> Optional.empty();
            };
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Optional<Expression> unary(UnaryExpr unary) {
        Expression operand = unary.getExpression();
        return switch (unary.getOperator()) {
            case LOGICAL_COMPLEMENT -> booleanValue(operand).map(value -> new BooleanLiteralExpr(!value));
            case MINUS -> intValue(operand).flatMap(value -> exact(() -> Math.negateExact(value)));
            case PLUS -> intValue(operand).map(value -> integralLiteral(value));
            default -> Optional.empty();
        };
    }

    private static Optional<Expression> exact(java.util.function.IntSupplier operation) {
        try {
            return Optional.of(integralLiteral(operation.getAsInt()));
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
    }

    private static Optional<Expression> binary(BinaryExpr binary) {
        Expression left = binary.getLeft();
        Expression right = binary.getRight();
        Optional<Integer> leftNumber = intValue(left);
        Optional<Integer> rightNumber = intValue(right);
        if (leftNumber.isPresent() && rightNumber.isPresent()) {
            return integral(binary.getOperator(), leftNumber.get(), rightNumber.get());
        }
        Optional<Boolean> leftTruth = booleanValue(left);
        Optional<Boolean> rightTruth = booleanValue(right);
        return switch (binary.getOperator()) {
            case AND -> leftTruth.map(value -> value ? right : (Expression) new BooleanLiteralExpr(false))
                    .or(() -> rightTruth.filter(value -> value).map(value -> left));
            case OR -> leftTruth.map(value -> value ? (Expression) new BooleanLiteralExpr(true) : right)
                    .or(() -> rightTruth.filter(value -> !value).map(value -> left));
            case EQUALS -> both(leftTruth, rightTruth).map(pair -> new BooleanLiteralExpr(pair[0] == pair[1]));
            case NOT_EQUALS, XOR -> both(leftTruth, rightTruth).map(pair -> new BooleanLiteralExpr(pair[0] != pair[1]));
            default -> Optional.empty();
        };
    }

    private static Optional<boolean[]> both(Optional<Boolean> left, Optional<Boolean> right) {
        return left.isPresent() && right.isPresent() ? Optional.of(new boolean[] {left.get(), right.get()})
                : Optional.empty();
    }

    private static Optional<Expression> integral(BinaryExpr.Operator operator, int left, int right) {
        boolean undefined = right == 0 || left == Integer.MIN_VALUE && right == -1;
        return switch (operator) {
            case PLUS -> exact(() -> Math.addExact(left, right));
            case MINUS -> exact(() -> Math.subtractExact(left, right));
            case MULTIPLY -> exact(() -> Math.multiplyExact(left, right));
            case DIVIDE -> undefined ? Optional.empty() : exact(() -> left / right);
            case REMAINDER -> undefined ? Optional.empty() : exact(() -> left % right);
            case EQUALS -> Optional.of(new BooleanLiteralExpr(left == right));
            case NOT_EQUALS -> Optional.of(new BooleanLiteralExpr(left != right));
            case LESS -> Optional.of(new BooleanLiteralExpr(left < right));
            case LESS_EQUALS -> Optional.of(new BooleanLiteralExpr(left <= right));
            case GREATER -> Optional.of(new BooleanLiteralExpr(left > right));
            case GREATER_EQUALS -> Optional.of(new BooleanLiteralExpr(left >= right));
            default -> Optional.empty();
        };
    }
}
