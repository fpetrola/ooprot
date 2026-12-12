package com.github.fpetrola.ooprot.metrics;

import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;

/**
 * Lo que hay adentro de una expresión que solo envuelve un nombre sin calcular nada (D-058, E-029, E-031):
 * paréntesis, cast, {@code x + 0}, {@code x - 0}, {@code x * 1}, {@code "" + x}, {@code Objects.requireNonNull(x)},
 * {@code Optional.of(x)}, {@code Optional.ofNullable(x)}, {@code List/Set/Map.copyOf(x)},
 * {@code Collections.unmodifiable*(x)}, {@code new ArrayList<>(x)} (y las demás colecciones del JDK),
 * {@code x.clone()} y {@code x.get(<literal>)}. Una creación de un tipo del dominio no es un envoltorio: es
 * un valor derivado.
 */
final class TrivialWrapper {

    private static final Set<String> WRAPPING_STATICS = Set.of("Objects.requireNonNull", "Optional.of",
            "Optional.ofNullable", "List.copyOf", "Set.copyOf", "Map.copyOf", "Collections.unmodifiableList",
            "Collections.unmodifiableSet", "Collections.unmodifiableMap", "Collections.unmodifiableCollection",
            "Collections.unmodifiableSortedSet", "Collections.unmodifiableSortedMap", "Collections.unmodifiableNavigableSet",
            "Collections.unmodifiableNavigableMap", "Collections.unmodifiableSequencedCollection");
    private static final Set<String> COPYING_COLLECTIONS = Set.of("ArrayList", "LinkedList", "HashSet", "LinkedHashSet",
            "TreeSet", "HashMap", "LinkedHashMap", "TreeMap", "ArrayDeque", "Vector");
    private static final Unwrap UNWRAP = new Unwrap();

    private final Expression expression;

    TrivialWrapper(Expression expression) {
        this.expression = expression;
    }

    /** El campo envuelto ({@code f} o {@code this.f}), si la expresión solo envuelve uno. */
    Optional<String> field() {
        return Optional.ofNullable(expression.accept(UNWRAP, null)).flatMap(TrivialWrapper::fieldNamed);
    }

    /** El nombre simple envuelto ({@code p}), si la expresión solo envuelve uno. */
    Optional<String> name() {
        return Optional.ofNullable(expression.accept(UNWRAP, null)).flatMap(Expression::toNameExpr)
                .map(NameExpr::getNameAsString);
    }

    private static Optional<String> fieldNamed(Expression expression) {
        if (expression.isNameExpr()) {
            return Optional.of(expression.asNameExpr().getNameAsString());
        }
        return expression.toFieldAccessExpr().filter(access -> access.getScope() instanceof ThisExpr)
                .map(FieldAccessExpr::getNameAsString);
    }

    /** Devuelve la expresión de adentro de los envoltorios (un nombre o {@code this.f}), o {@code null}. */
    private static final class Unwrap extends GenericVisitorWithDefaults<Expression, Void> {

        @Override
        public Expression defaultAction(Node node, Void unused) {
            return null;
        }

        @Override
        public Expression visit(NameExpr name, Void unused) {
            return name;
        }

        @Override
        public Expression visit(FieldAccessExpr access, Void unused) {
            return access.getScope() instanceof ThisExpr ? access : null;
        }

        @Override
        public Expression visit(EnclosedExpr enclosed, Void unused) {
            return enclosed.getInner().accept(this, null);
        }

        @Override
        public Expression visit(CastExpr cast, Void unused) {
            return cast.getExpression().accept(this, null);
        }

        @Override
        public Expression visit(BinaryExpr binary, Void unused) {
            if (isNeutral(binary.getOperator(), binary.getRight())) {
                return binary.getLeft().accept(this, null);
            }
            if (binary.getOperator() == BinaryExpr.Operator.PLUS && isNeutral(binary.getOperator(), binary.getLeft())
                    || binary.getOperator() == BinaryExpr.Operator.MULTIPLY && isNeutral(binary.getOperator(), binary.getLeft())) {
                return binary.getRight().accept(this, null);
            }
            return null;
        }

        @Override
        public Expression visit(MethodCallExpr call, Void unused) {
            String scope = call.getScope().map(Expression::toString).orElse("");
            if (WRAPPING_STATICS.contains(scope + "." + call.getNameAsString()) && !call.getArguments().isEmpty()
                    && call.getArguments().stream().skip(1).allMatch(Expression::isLiteralExpr)) {
                return call.getArgument(0).accept(this, null);
            }
            boolean cloneOrConstantIndex = call.getScope().isPresent()
                    && ("clone".equals(call.getNameAsString()) && call.getArguments().isEmpty()
                            || "get".equals(call.getNameAsString()) && call.getArguments().size() == 1
                                    && call.getArgument(0).isLiteralExpr());
            return cloneOrConstantIndex ? call.getScope().get().accept(this, null) : null;
        }

        @Override
        public Expression visit(ObjectCreationExpr creation, Void unused) {
            boolean copy = COPYING_COLLECTIONS.contains(creation.getType().getNameAsString())
                    && creation.getArguments().size() == 1 && creation.getAnonymousClassBody().isEmpty();
            return copy ? creation.getArgument(0).accept(this, null) : null;
        }

        /** {@code x + 0}, {@code x - 0}, {@code x + ""}, {@code x * 1}, {@code x / 1}: no cambian el valor. */
        private static boolean isNeutral(BinaryExpr.Operator operator, Expression operand) {
            if (!(operand instanceof LiteralExpr)) {
                return false;
            }
            String literal = operand.toString().replaceAll("[lLdDfF]$", "");
            return switch (operator) {
                case PLUS -> literal.equals("\"\"") || literal.matches("0+(\\.0*)?");
                case MINUS -> literal.matches("0+(\\.0*)?");
                case MULTIPLY, DIVIDE -> literal.matches("1(\\.0*)?");
                default -> false;
            };
        }
    }
}
