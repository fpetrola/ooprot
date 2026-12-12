package com.github.fpetrola.ooprot.metrics;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;

/**
 * Complejidad ciclomática de McCabe de un cuerpo (D-036): 1 + puntos de decisión. Cuenta 1 por
 * {@code if}, {@code for}, for-each, {@code while}, {@code do}, {@code catch}, ternario, {@code &&},
 * {@code ||}, por cada etiqueta de {@code case} (no {@code default}) y por cada guarda {@code when},
 * y 1 por cada lambda y por cada método, constructor o bloque de una clase anónima o local que el
 * cuerpo declare (un camino de ejecución aparte, E-038).
 */
final class CyclomaticComplexity {

    private static final Decisions DECISIONS = new Decisions();

    private final Node body;

    CyclomaticComplexity(Node body) {
        this.body = body;
    }

    int value() {
        return 1 + decisions();
    }

    /** Solo los puntos de decisión: un inicializador de campo sin decisiones no suma (E-039). */
    int decisions() {
        return new OperationBody(body).nodes().stream().mapToInt(node -> node.accept(DECISIONS, null)).sum();
    }

    /** Los puntos de decisión de un nodo, sin recorrer sus hijos. */
    private static final class Decisions extends GenericVisitorWithDefaults<Integer, Void> {

        @Override
        public Integer defaultAction(Node node, Void unused) {
            return 0;
        }

        @Override
        public Integer visit(IfStmt node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(ForStmt node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(ForEachStmt node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(WhileStmt node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(DoStmt node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(CatchClause node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(ConditionalExpr node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(LambdaExpr node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(MethodDeclaration node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(ConstructorDeclaration node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(InitializerDeclaration node, Void unused) {
            return 1;
        }

        @Override
        public Integer visit(BinaryExpr node, Void unused) {
            return node.getOperator() == BinaryExpr.Operator.AND || node.getOperator() == BinaryExpr.Operator.OR ? 1 : 0;
        }

        @Override
        public Integer visit(SwitchEntry node, Void unused) {
            return node.getLabels().size() + (node.getGuard().isPresent() ? 1 : 0);
        }
    }
}
