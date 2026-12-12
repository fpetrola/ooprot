package com.github.fpetrola.ooprot.metrics;

import java.util.Optional;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.EnumConstantDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * El tipo estático de una expresión. Primero lo calcula el symbol solver; donde el solver no completa la
 * inferencia (D-036, límites), se deduce sin adivinar:
 * <ul>
 * <li>el resultado de una llamada: el tipo de retorno del método (el que resuelve el solver o, si no,
 *     el único candidato con ese nombre y aridad en el tipo del receptor), con los parámetros de tipo
 *     del receptor sustituidos ({@code mapa.computeIfAbsent(k, f)} sobre {@code Map<K, List<V>>} es
 *     {@code List<V>});</li>
 * <li>{@code super} y {@code this} en el cuerpo de una constante de enum: el enum.</li>
 * </ul>
 * Si tampoco se puede, lanza la excepción del solver: quien la usa falla cerrado (D-042).
 */
public final class StaticType {

    private final Expression expression;

    public StaticType(Expression expression) {
        this.expression = expression;
    }

    /** El tipo; lanza {@link RuntimeException} si no se puede saber. */
    /**
     * El tipo declarado de un nombre que el solver no tipa en su contexto (el receptor de
     * {@code libro::equals}): el de la declaración a la que resuelve el nombre.
     */
    private static Optional<ResolvedType> declaredTypeOf(NameExpr name) {
        try {
            return Optional.of(name.resolve().getType());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public ResolvedType resolve() {
        try {
            ResolvedType type = expression.calculateResolvedType();
            if (expression instanceof NameExpr name && isUnknownElement(type)) {
                return new StreamElement(name).type().orElse(type);
            }
            return type;
        } catch (RuntimeException e) {
            if (expression instanceof EnclosedExpr enclosed) {
                return new StaticType(enclosed.getInner()).resolve();
            }
            if (expression instanceof MethodCallExpr call) {
                return new Invocation(call).returnType().orElseThrow(() -> e);
            }
            if (expression instanceof SuperExpr || expression instanceof ThisExpr) {
                return enclosingTypeOf(expression).orElseThrow(() -> e);
            }
            if (expression instanceof NameExpr name) {
                return declaredTypeOf(name).orElseThrow(() -> e);
            }
            throw e;
        }
    }

    /** Una variable de tipo, sola o como cota de lo que el solver infiere para el parámetro de una lambda. */
    private static boolean isUnknownElement(ResolvedType type) {
        return type.isTypeVariable() || type.isConstraint() && type.asConstraintType().getBound().isTypeVariable()
                || type.isWildcard() && type.asWildcard().isBounded() && type.asWildcard().getBoundedType().isTypeVariable();
    }

    /**
     * El tipo que encierra una expresión sin receptor, {@code this} o {@code super}: en el cuerpo de una
     * constante de enum, el enum (el solver no resuelve {@code super} ahí); si no, el tipo que la declara.
     */
    static java.util.Optional<ResolvedType> enclosingTypeOf(Node node) {
        java.util.Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent()) {
            if (ancestor.get() instanceof EnumConstantDeclaration constant) {
                return constant.findAncestor(EnumDeclaration.class).map(StaticType::typeOf);
            }
            if (ancestor.get() instanceof TypeDeclaration<?> type) {
                return java.util.Optional.of(typeOf(type));
            }
            ancestor = ancestor.get().getParentNode();
        }
        return java.util.Optional.empty();
    }

    private static ResolvedType typeOf(TypeDeclaration<?> type) {
        return new com.github.javaparser.resolution.model.typesystem.ReferenceTypeImpl(type.resolve());
    }

    @Override
    public String toString() {
        return expression.toString();
    }
}
