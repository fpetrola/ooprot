package com.github.fpetrola.ooprot.parser;

import java.util.EnumSet;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;

/**
 * Si una expresión tiene forma de condición: comparación, conector lógico, negación, mensaje, nombre,
 * acceso a un campo, literal booleano, {@code instanceof} o ternario de condiciones. Lo demás (asignación,
 * cuenta, literal que no es booleano, lambda, creación) no lo es. Que un mensaje devuelva {@code boolean}
 * lo decide javac.
 */
final class BooleanShape extends GenericVisitorWithDefaults<Boolean, Void> {

    private static final Set<BinaryExpr.Operator> BOOLEAN_OPERATORS = EnumSet.of(BinaryExpr.Operator.OR,
            BinaryExpr.Operator.AND, BinaryExpr.Operator.EQUALS, BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS,
            BinaryExpr.Operator.GREATER, BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS);

    @Override
    public Boolean defaultAction(Node node, Void unused) {
        return false;
    }

    @Override
    public Boolean visit(EnclosedExpr enclosed, Void unused) {
        return enclosed.getInner().accept(this, null);
    }

    @Override
    public Boolean visit(BinaryExpr binary, Void unused) {
        return BOOLEAN_OPERATORS.contains(binary.getOperator());
    }

    @Override
    public Boolean visit(UnaryExpr unary, Void unused) {
        return unary.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT;
    }

    @Override
    public Boolean visit(ConditionalExpr conditional, Void unused) {
        return conditional.getThenExpr().accept(this, null) && conditional.getElseExpr().accept(this, null);
    }

    @Override
    public Boolean visit(MethodCallExpr call, Void unused) {
        return true;
    }

    @Override
    public Boolean visit(NameExpr name, Void unused) {
        return true;
    }

    @Override
    public Boolean visit(FieldAccessExpr access, Void unused) {
        return true;
    }

    @Override
    public Boolean visit(BooleanLiteralExpr literal, Void unused) {
        return true;
    }

    @Override
    public Boolean visit(InstanceOfExpr instanceOf, Void unused) {
        return true;
    }
}
