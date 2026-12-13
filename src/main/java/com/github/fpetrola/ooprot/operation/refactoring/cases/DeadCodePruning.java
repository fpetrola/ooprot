package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.BreakStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.LabeledStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.SynchronizedStmt;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.stmt.WhileStmt;

/**
 * La poda de la especialización (9b.2), sobre sentencias ya plegadas: un {@code if} con condición literal queda en su
 * rama; un {@code switch} de sentencia con selector literal queda en las sentencias de la entrada elegida (flechas o dos
 * puntos con etiquetas agrupadas y caída hasta el {@code break}); un {@code switch} de expresión cuya entrada elegida
 * lanza queda en ese {@code throw} si es la expresión entera de un {@code return}, de una asignación o de una
 * sentencia; y el código después de un {@code return}, {@code throw}, {@code break}, {@code continue} o {@code yield},
 * que javac rechazaría, se borra. Los bloques que quedan anidados se aplanan si no declaran variables locales (dos ramas
 * con la misma variable quedan en bloques separados). Lo que no puede podar (un {@code break} anidado dentro de la
 * entrada elegida) queda como está: el residuo lo encuentra.
 */
public final class DeadCodePruning {

    private DeadCodePruning() {
    }

    /** Poda el bloque en el lugar. */
    public static void prune(BlockStmt block) {
        NodeList<Statement> kept = new NodeList<>();
        for (Statement statement : new ArrayList<>(block.getStatements())) {
            boolean abrupt = false;
            for (Statement pruned : pruned(statement)) {
                if (pruned instanceof BlockStmt inner && declaresNoLocals(inner)) {
                    for (Statement nested : new ArrayList<>(inner.getStatements())) {
                        kept.add(nested);
                        if (endsAbruptly(nested)) {
                            abrupt = true;
                            break;
                        }
                    }
                } else {
                    kept.add(pruned);
                    abrupt = endsAbruptly(pruned);
                }
                if (abrupt) {
                    break;
                }
            }
            if (abrupt) {
                break;
            }
        }
        block.setStatements(kept);
    }

    /** Las sentencias que quedan en lugar de una. */
    private static List<Statement> pruned(Statement statement) {
        return switch (statement) {
            case BlockStmt block -> {
                prune(block);
                yield List.of(block);
            }
            case IfStmt ifStmt -> prunedIf(ifStmt);
            case SwitchStmt switchStmt -> prunedSwitch(switchStmt);
            case ReturnStmt returnStmt -> returnStmt.getExpression().flatMap(DeadCodePruning::thrownBySwitch)
                    .map(List::of).orElse(List.of(statement));
            case ExpressionStmt expressionStmt -> thrownBySwitch(assignedOrSelf(expressionStmt.getExpression()))
                    .map(List::of).orElse(List.of(statement));
            case WhileStmt loop -> {
                loop.setBody(single(pruned(loop.getBody())));
                yield List.of(statement);
            }
            case DoStmt loop -> {
                loop.setBody(single(pruned(loop.getBody())));
                yield List.of(statement);
            }
            case ForStmt loop -> {
                loop.setBody(single(pruned(loop.getBody())));
                yield List.of(statement);
            }
            case ForEachStmt loop -> {
                loop.setBody(single(pruned(loop.getBody())));
                yield List.of(statement);
            }
            case LabeledStmt labeled -> {
                labeled.setStatement(single(pruned(labeled.getStatement())));
                yield List.of(statement);
            }
            case SynchronizedStmt synchronizedStmt -> {
                prune(synchronizedStmt.getBody());
                yield List.of(statement);
            }
            case TryStmt tryStmt -> {
                prune(tryStmt.getTryBlock());
                tryStmt.getCatchClauses().forEach(clause -> prune(clause.getBody()));
                tryStmt.getFinallyBlock().ifPresent(DeadCodePruning::prune);
                yield List.of(statement);
            }
            default -> List.of(statement);
        };
    }

    private static List<Statement> prunedIf(IfStmt ifStmt) {
        ifStmt.setThenStmt(single(pruned(ifStmt.getThenStmt())));
        ifStmt.getElseStmt().ifPresent(otherwise -> ifStmt.setElseStmt(single(pruned(otherwise))));
        Optional<Boolean> condition = ConstantFolding.booleanValue(ifStmt.getCondition());
        if (condition.isEmpty()) {
            return List.of(ifStmt);
        }
        if (condition.get()) {
            return List.of(ifStmt.getThenStmt());
        }
        return ifStmt.getElseStmt().map(List::of).orElse(List.of());
    }

    private static List<Statement> prunedSwitch(SwitchStmt switchStmt) {
        Optional<SwitchEntry> chosen = ConstantFolding.chosenEntry(switchStmt.getSelector(), switchStmt.getEntries());
        if (chosen.isEmpty()) {
            for (SwitchEntry entry : switchStmt.getEntries()) {
                // Un bloque de trabajo con una copia de la lista: las sentencias podadas vuelven a ser hijas de la rama
                // (antes quedaban colgadas del bloque y nadie las recorría, revisión de las correcciones de la 9b).
                BlockStmt work = new BlockStmt();
                work.setStatements(new NodeList<>(entry.getStatements()));
                prune(work);
                entry.setStatements(new NodeList<>(work.getStatements()));
            }
            return List.of(switchStmt);
        }
        if (chosen.get() == ConstantFolding.NO_ENTRY) {
            return List.of();
        }
        List<Statement> collected = new ArrayList<>();
        NodeList<SwitchEntry> entries = switchStmt.getEntries();
        boolean done = false;
        for (int i = entries.indexOf(chosen.get()); i < entries.size() && !done; i++) {
            SwitchEntry entry = entries.get(i);
            for (Statement statement : entry.getStatements()) {
                if (statement instanceof BreakStmt breakStmt && breakStmt.getLabel().isEmpty()) {
                    done = true;
                    break;
                }
                collected.add(statement);
            }
            done = done || entry.getType() != SwitchEntry.Type.STATEMENT_GROUP
                    || !collected.isEmpty() && endsAbruptly(collected.getLast());
        }
        if (collected.stream().anyMatch(DeadCodePruning::breaksOutOfSwitch)) {
            return List.of(switchStmt);
        }
        BlockStmt block = new BlockStmt(new NodeList<>(collected));
        prune(block);
        return List.of(block);
    }

    /** Si la sentencia tiene un {@code break} sin etiqueta que sale del {@code switch} (no de un bucle o switch anidado). */
    private static boolean breaksOutOfSwitch(Statement statement) {
        return statement.findAll(BreakStmt.class, breakStmt -> breakStmt.getLabel().isEmpty()).stream()
                .anyMatch(breakStmt -> !insideLoopOrSwitchWithin(breakStmt, statement));
    }

    private static boolean insideLoopOrSwitchWithin(Node node, Statement limit) {
        Optional<Node> current = node.getParentNode();
        while (current.isPresent() && current.get() != limit.getParentNode().orElse(null)) {
            Node candidate = current.get();
            if (candidate instanceof WhileStmt || candidate instanceof DoStmt || candidate instanceof ForStmt
                    || candidate instanceof ForEachStmt || candidate instanceof SwitchStmt) {
                return true;
            }
            if (candidate == limit) {
                return false;
            }
            current = candidate.getParentNode();
        }
        return false;
    }

    private static Expression assignedOrSelf(Expression expression) {
        return expression instanceof AssignExpr assign && assign.getOperator() == AssignExpr.Operator.ASSIGN
                ? assign.getValue() : expression;
    }

    private static Optional<Statement> thrownBySwitch(Expression expression) {
        return expression instanceof SwitchExpr switchExpr ? ConstantFolding.thrownBy(switchExpr) : Optional.empty();
    }

    private static Statement single(List<Statement> statements) {
        return statements.size() == 1 ? statements.getFirst() : new BlockStmt(new NodeList<>(statements));
    }

    private static boolean declaresNoLocals(BlockStmt block) {
        return block.getStatements().stream().noneMatch(statement -> statement.isLocalClassDeclarationStmt()
                || statement.isLocalRecordDeclarationStmt()
                || statement instanceof ExpressionStmt expression && expression.getExpression().isVariableDeclarationExpr());
    }

    /** Si la sentencia no puede terminar normalmente (lo que sigue es inalcanzable). */
    static boolean endsAbruptly(Statement statement) {
        return switch (statement) {
            case ReturnStmt ignored -> true;
            case com.github.javaparser.ast.stmt.ThrowStmt ignored -> true;
            case BreakStmt ignored -> true;
            case com.github.javaparser.ast.stmt.ContinueStmt ignored -> true;
            case com.github.javaparser.ast.stmt.YieldStmt ignored -> true;
            case BlockStmt block -> block.getStatements().getLast().map(DeadCodePruning::endsAbruptly).orElse(false);
            case IfStmt ifStmt -> ifStmt.getElseStmt().isPresent() && endsAbruptly(ifStmt.getThenStmt())
                    && endsAbruptly(ifStmt.getElseStmt().get());
            case SwitchStmt switchStmt -> switchEndsAbruptly(switchStmt);
            default -> false;
        };
    }

    /**
     * Como javac: un {@code switch} de sentencia no termina normalmente si tiene {@code default}, ningún {@code break}
     * sale de él y su última rama (o, con flechas, cada rama) termina abruptamente (revisión de las correcciones de la 9b,
     * caso {@code rv_c05}).
     */
    private static boolean switchEndsAbruptly(SwitchStmt switchStmt) {
        NodeList<SwitchEntry> entries = switchStmt.getEntries();
        if (entries.isEmpty() || entries.stream().noneMatch(SwitchEntry::isDefault)
                || entries.stream().flatMap(entry -> entry.getStatements().stream()).anyMatch(DeadCodePruning::breaksOutOfSwitch)) {
            return false;
        }
        if (entries.stream().allMatch(entry -> entry.getType() == SwitchEntry.Type.STATEMENT_GROUP)) {
            return entries.getLast().flatMap(last -> last.getStatements().getLast()).map(DeadCodePruning::endsAbruptly)
                    .orElse(false);
        }
        return entries.stream().allMatch(entry -> switch (entry.getType()) {
            case THROWS_STATEMENT -> true;
            case BLOCK -> entry.getStatements().getFirst().map(DeadCodePruning::endsAbruptly).orElse(false);
            default -> false;
        });
    }
}
