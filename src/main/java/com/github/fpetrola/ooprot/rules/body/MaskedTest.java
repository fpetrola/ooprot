package com.github.fpetrola.ooprot.rules.body;

import java.util.Optional;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;

/**
 * Para {@code TYPE_DISPATCH} (D-160, tramo 12d): el normalizador de máscaras. Antes de contar pruebas, {@code (x & m)},
 * {@code ((x >> s) & m)}, {@code (x >>> s & m)} y {@code (x >> s)} con {@code m} y {@code s} literales o constantes
 * {@code static final} enteras son el discriminador {@code x} con una máscara que forma parte del caso: una cadena de
 * {@code (op & 0xC0) == 0x40} es una cadena sobre {@code op}. Si la máscara o el corrimiento no son constantes (un campo o
 * un parámetro, como {@code (value & mask) == expected} en un {@code BitPattern}), es el reconocimiento genérico que
 * necesita la salida, no una prueba de caso ({@link #isGeneric}).
 */
final class MaskedTest {

    /** El discriminador {@code subject} visto a través de la máscara canónica {@code mask} ({@code &0xC0}, {@code >>3&0x07}). */
    record Masked(Expression subject, String mask) {
    }

    private MaskedTest() {
    }

    /** La expresión normalizada, si es una máscara o un corrimiento con operandos constantes. */
    static Optional<Masked> of(Expression expression) {
        Expression value = Discriminator.unwrapped(expression);
        if (!(value instanceof BinaryExpr binary)) {
            return Optional.empty();
        }
        if (binary.getOperator() == BinaryExpr.Operator.BINARY_AND) {
            Expression left = Discriminator.unwrapped(binary.getLeft());
            Expression right = Discriminator.unwrapped(binary.getRight());
            boolean leftConstant = isConstant(left);
            boolean rightConstant = isConstant(right);
            if (leftConstant == rightConstant) {
                return Optional.empty();
            }
            Expression masked = leftConstant ? right : left;
            String mask = "&" + (leftConstant ? left : right);
            Optional<Masked> shifted = shift(masked);
            if (shifted.isPresent()) {
                return Optional.of(new Masked(shifted.get().subject(), shifted.get().mask() + mask));
            }
            return isShift(masked) ? Optional.empty() : Optional.of(new Masked(masked, mask));
        }
        return shift(value);
    }

    /**
     * Si la expresión es una máscara o un corrimiento con la máscara o el corrimiento en algo que no es constante: el
     * reconocimiento genérico de un patrón de bits, que no es una prueba de caso.
     */
    static boolean isGeneric(Expression expression) {
        Expression value = Discriminator.unwrapped(expression);
        return (value instanceof BinaryExpr binary && binary.getOperator() == BinaryExpr.Operator.BINARY_AND
                || isShift(value)) && of(value).isEmpty();
    }

    private static Optional<Masked> shift(Expression expression) {
        Expression value = Discriminator.unwrapped(expression);
        if (!isShift(value)) {
            return Optional.empty();
        }
        BinaryExpr binary = (BinaryExpr) value;
        Expression amount = Discriminator.unwrapped(binary.getRight());
        Expression shifted = Discriminator.unwrapped(binary.getLeft());
        if (!isConstant(amount) || isConstant(shifted)) {
            return Optional.empty();
        }
        return Optional.of(new Masked(shifted, binary.getOperator().asString() + amount));
    }

    private static boolean isShift(Expression value) {
        return value instanceof BinaryExpr binary && (binary.getOperator() == BinaryExpr.Operator.SIGNED_RIGHT_SHIFT
                || binary.getOperator() == BinaryExpr.Operator.UNSIGNED_RIGHT_SHIFT);
    }

    /** Un literal entero o una constante {@code static final} entera. */
    private static boolean isConstant(Expression expression) {
        return Discriminator.constant(expression, false, Optional.empty())
                .filter(constant -> constant.kind() == Discriminator.Kind.INTEGRAL).isPresent();
    }
}
