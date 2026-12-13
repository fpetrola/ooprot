package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;

/**
 * El especializador de la Fase 9b (9b.2): evalúa un cuerpo para un caso conocido y se queda con lo que sobrevive. Sobre
 * una copia del cuerpo, de abajo hacia arriba, pliega cada expresión ({@link ConstantFolding}) y le pregunta al
 * {@link CaseOracle} cuánto vale en el caso; después poda ({@link DeadCodePruning}). El destino de una asignación, el
 * operando de {@code ++} o {@code --} y las etiquetas de un {@code switch} no se sustituyen. No mueve ramas a mano: la
 * cadena de {@code if}, el {@code switch} y los ternarios son entradas del mismo evaluador. Lo que no puede evaluar queda
 * en el resultado; decidir si eso impide el refactoring es del residuo.
 */
public final class CaseSpecializer {

    private final CaseOracle oracle;

    public CaseSpecializer(CaseOracle oracle) {
        this.oracle = oracle;
    }

    /** El cuerpo especializado para el caso del oráculo. El cuerpo dado no cambia. */
    public BlockStmt specialize(BlockStmt body) {
        BlockStmt copy = body.clone();
        substitute(copy);
        DeadCodePruning.prune(copy);
        return copy;
    }

    /** Una expresión especializada (por ejemplo, el argumento de una constante: {@code 1 + 1} da {@code 2}). */
    public Expression specialize(Expression expression) {
        BlockStmt holder = new BlockStmt(new com.github.javaparser.ast.NodeList<>(
                new com.github.javaparser.ast.stmt.ReturnStmt(expression.clone())));
        substitute(holder);
        return holder.getStatement(0).asReturnStmt().getExpression().orElseThrow();
    }

    private void substitute(Node node) {
        for (Node child : new ArrayList<>(node.getChildNodes())) {
            if (!isLeftAlone(node, child)) {
                substitute(child);
            }
        }
        if (node instanceof Expression expression && node.getParentNode().isPresent()) {
            Expression folded = ConstantFolding.fold(expression);
            Expression answered = oracle.answer(folded).orElse(folded);
            if (answered != expression) {
                expression.replace(answered);
            }
        }
    }

    private static boolean isLeftAlone(Node parent, Node child) {
        return parent instanceof AssignExpr assign && assign.getTarget() == child
                || parent instanceof UnaryExpr unary && isIncrementOrDecrement(unary)
                || parent instanceof SwitchEntry entry && entry.getLabels().contains(child);
    }

    private static boolean isIncrementOrDecrement(UnaryExpr unary) {
        return switch (unary.getOperator()) {
            case PREFIX_INCREMENT, PREFIX_DECREMENT, POSTFIX_INCREMENT, POSTFIX_DECREMENT -> true;
            default -> false;
        };
    }
}
