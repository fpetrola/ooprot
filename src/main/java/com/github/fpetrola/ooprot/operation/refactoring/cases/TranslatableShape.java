package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * La forma trasladable de un método del dueño especializado por caso (9b.3, segunda fuente). Solo dos:
 * <ul>
 * <li><b>Valor</b>: ningún caso asigna campos del dueño. El mensaje del rol recibe los parámetros del método más los
 * campos del dueño que lee el cuerpo, y devuelve lo mismo.</li>
 * <li><b>Transición</b>: el método es {@code void} y, en cada caso, la única asignación a un campo del dueño es al campo
 * de estado, como última sentencia. El mensaje del rol devuelve el rol: la asignación pasa a {@code return}, un
 * {@code return;} pasa a {@code return this;} y el caso que termina sin cambiar de estado devuelve {@code this}
 * (D-096).</li>
 * </ul>
 * Asignar otro campo, llamar a un método propio del dueño, usar {@code this} o mezclar valor y transición es
 * {@code OWNER_STATE_IN_BRANCH}. Los cuerpos se adaptan en el lugar, para no perder las marcas de los casos.
 */
public final class TranslatableShape {

    private static final String SUBCODE = "OWNER_STATE_IN_BRANCH";

    private final boolean transition;
    private final List<String> fieldsRead;
    private final Map<String, BlockStmt> bodies;

    private TranslatableShape(boolean transition, List<String> fieldsRead, Map<String, BlockStmt> bodies) {
        this.transition = transition;
        this.fieldsRead = List.copyOf(fieldsRead);
        this.bodies = bodies;
    }

    /**
     * La forma del método con sus cuerpos por caso. Los impedimentos van al residuo; si hay alguno, la forma que se
     * devuelve no sirve para generar código.
     *
     * @param ownerFields los campos de instancia del dueño, incluido el de estado
     */
    public static TranslatableShape of(MethodDeclaration method, String owner, Map<String, BlockStmt> bodiesByCase,
            String stateField, Set<String> ownerFields, Residue residue) {
        String where = owner + "." + method.getNameAsString();
        Set<String> locals = localNames(method, bodiesByCase.values());
        Set<String> fields = new LinkedHashSet<>(ownerFields);
        fields.removeAll(locals);
        boolean returnsVoid = method.getType().isVoidType();
        boolean anyStateAssignment = false;
        Set<String> read = new LinkedHashSet<>();
        int before = residue.items().size();
        if (!locals.contains(stateField)) {
            stateReadAfterAssignment(method, stateField, where, residue);
        }
        for (Map.Entry<String, BlockStmt> entry : bodiesByCase.entrySet()) {
            String caseName = entry.getKey();
            BlockStmt body = entry.getValue();
            for (Node node : body.findAll(Node.class)) {
                Optional<String> assigned = assignedField(node, fields);
                if (assigned.isPresent()) {
                    if (!assigned.get().equals(stateField)) {
                        residue.add(SUBCODE, where, caseName, node.toString(), "el caso asigna otro campo del dueño ("
                                + assigned.get() + ")");
                    } else if (!returnsVoid) {
                        residue.add(SUBCODE, where, caseName, node.toString(), "el método devuelve un valor y además cambia"
                                + " el estado: mezcla valor y transición");
                    } else if (!isLastStatement(node, body)) {
                        residue.add(SUBCODE, where, caseName, node.toString(), "la asignación al estado no es la última"
                                + " sentencia del caso");
                    } else {
                        anyStateAssignment = true;
                    }
                } else if (node instanceof MethodCallExpr call && (call.getScope().isEmpty()
                        || call.getScope().get() instanceof ThisExpr)) {
                    residue.add(SUBCODE, where, caseName, call.toString(), "el caso llama a un método propio del dueño");
                } else if (node instanceof com.github.javaparser.ast.expr.SuperExpr parent) {
                    residue.add(SUBCODE, where, caseName, parent.getParentNode().orElse(parent).toString(), "el caso usa"
                            + " super: en el rol sería otra clase");
                } else if (node instanceof ThisExpr self && !isFieldRead(self, fields)) {
                    residue.add(SUBCODE, where, caseName, self.getParentNode().orElse(self).toString(), "el caso usa this");
                } else {
                    fieldRead(node, fields).filter(field -> !field.equals(stateField)).ifPresent(read::add);
                }
            }
        }
        if (residue.items().size() > before) {
            return new TranslatableShape(false, List.of(), bodiesByCase);
        }
        bodiesByCase.values().forEach(body -> body.findAll(FieldAccessExpr.class, access -> access.getScope() instanceof ThisExpr
                && read.contains(access.getNameAsString())).forEach(access -> access.replace(new NameExpr(access.getNameAsString()))));
        if (anyStateAssignment) {
            bodiesByCase.values().forEach(body -> asTransition(body, stateField));
        }
        return new TranslatableShape(anyStateAssignment, new ArrayList<>(read), new LinkedHashMap<>(bodiesByCase));
    }

    /**
     * El oráculo contesta el estado que el dueño tiene al empezar el método. Si el cuerpo original puede leer el estado
     * después de asignarlo (una lectura que está después de una asignación, o una asignación dentro de un bucle o de
     * una lambda, que se puede repetir), esa respuesta ya no vale y el método no se traslada. Se mira el cuerpo
     * original, antes de especializar y podar (revisión de los pasos 1 a 7, caso {@code seqifs}).
     */
    private static void stateReadAfterAssignment(MethodDeclaration method, String stateField, String where,
            Residue residue) {
        Optional<BlockStmt> body = method.getBody();
        if (body.isEmpty()) {
            return;
        }
        Set<String> state = Set.of(stateField);
        List<Node> assignments = body.get().findAll(Node.class, node -> assignedField(node, state).isPresent());
        for (Node assignment : assignments) {
            if (repeatable(assignment)) {
                residue.add(SUBCODE, where, "", assignment.toString(), "asigna el estado dentro de un bucle o de una"
                        + " lambda: el estado que se lee después ya no es el del principio del método");
                return;
            }
        }
        Optional<Node> first = assignments.stream().filter(node -> node.getRange().isPresent())
                .min((one, other) -> one.getRange().get().begin.compareTo(other.getRange().get().begin));
        if (first.isEmpty()) {
            return;
        }
        var end = first.get().getRange().get().end;
        body.get().findAll(Node.class, node -> fieldRead(node, state).isPresent() && node.getRange().isPresent()
                && node.getRange().get().begin.isAfter(end)).stream().findFirst().ifPresent(read -> residue.add(SUBCODE,
                where, "", read.getParentNode().orElse(read).toString(), "lee el estado después de una asignación"
                        + " posible: el refactoring evalúa cada caso con el estado del principio del método"));
    }

    private static boolean repeatable(Node node) {
        for (Node parent = node.getParentNode().orElse(null); parent != null && !(parent instanceof MethodDeclaration);
                parent = parent.getParentNode().orElse(null)) {
            if (parent instanceof com.github.javaparser.ast.stmt.ForStmt
                    || parent instanceof com.github.javaparser.ast.stmt.ForEachStmt
                    || parent instanceof com.github.javaparser.ast.stmt.WhileStmt
                    || parent instanceof com.github.javaparser.ast.stmt.DoStmt
                    || parent instanceof com.github.javaparser.ast.expr.LambdaExpr) {
                return true;
            }
        }
        return false;
    }

    public boolean isTransition() {
        return transition;
    }

    /** Los campos del dueño que el cuerpo lee (sin el de estado), en el orden en que aparecen: parámetros nuevos. */
    public List<String> fieldsRead() {
        return fieldsRead;
    }

    /** El cuerpo del caso, adaptado a la forma (todavía con las marcas de los casos). */
    public BlockStmt bodyFor(String caseName) {
        return bodies.get(caseName);
    }

    private static void asTransition(BlockStmt body, String stateField) {
        for (ExpressionStmt assignment : body.findAll(ExpressionStmt.class, statement -> followedByBareReturn(statement)
                && statement.getExpression() instanceof AssignExpr assign && isStateTarget(assign.getTarget(), stateField))) {
            BlockStmt block = (BlockStmt) assignment.getParentNode().orElseThrow();
            int index = block.getStatements().indexOf(assignment);
            block.getStatements().remove(index + 1);
            assignment.replace(new ReturnStmt(((AssignExpr) assignment.getExpression()).getValue()));
        }
        body.findAll(ReturnStmt.class, returned -> returned.getExpression().isEmpty())
                .forEach(returned -> returned.setExpression(new ThisExpr()));
        NodeList<Statement> statements = body.getStatements();
        Optional<Statement> last = statements.getLast();
        if (last.isPresent() && last.get() instanceof ExpressionStmt expression
                && expression.getExpression() instanceof AssignExpr assign && isStateTarget(assign.getTarget(), stateField)) {
            Expression value = assign.getValue();
            expression.replace(new ReturnStmt(value));
        } else if (last.isEmpty() || !DeadCodePruning.endsAbruptly(last.get())) {
            statements.add(new ReturnStmt(new ThisExpr()));
        }
    }

    private static boolean isStateTarget(Expression target, String stateField) {
        return target instanceof NameExpr name && name.getNameAsString().equals(stateField)
                || target instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                        && access.getNameAsString().equals(stateField);
    }

    /** El campo del dueño que asigna el nodo ({@code f = ...}, {@code this.f += ...}, {@code f++}). */
    private static Optional<String> assignedField(Node node, Set<String> fields) {
        Expression target = switch (node) {
            case AssignExpr assign -> assign.getTarget();
            case UnaryExpr unary when switch (unary.getOperator()) {
                case PREFIX_INCREMENT, PREFIX_DECREMENT, POSTFIX_INCREMENT, POSTFIX_DECREMENT -> true;
                default -> false;
            } -> unary.getExpression();
            default -> null;
        };
        if (target == null) {
            return Optional.empty();
        }
        return fieldNamed(target, fields);
    }

    private static Optional<String> fieldRead(Node node, Set<String> fields) {
        if (node instanceof NameExpr name) {
            return fieldNamed(name, fields).filter(field -> !isAssignmentTarget(name));
        }
        if (node instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr) {
            return fieldNamed(access, fields).filter(field -> !isAssignmentTarget(access));
        }
        return Optional.empty();
    }

    private static boolean isAssignmentTarget(Expression expression) {
        return expression.getParentNode().filter(parent -> parent instanceof AssignExpr assign
                && assign.getTarget() == expression).isPresent();
    }

    private static Optional<String> fieldNamed(Expression target, Set<String> fields) {
        if (target instanceof NameExpr name && fields.contains(name.getNameAsString())) {
            return Optional.of(name.getNameAsString());
        }
        if (target instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                && fields.contains(access.getNameAsString())) {
            return Optional.of(access.getNameAsString());
        }
        return Optional.empty();
    }

    private static boolean isFieldRead(ThisExpr self, Set<String> fields) {
        return self.getParentNode().filter(parent -> parent instanceof FieldAccessExpr access && access.getScope() == self
                && fields.contains(access.getNameAsString())).isPresent();
    }

    /**
     * Si la asignación es la última sentencia del caso, o la sigue un {@code return;} en su bloque
     * ({@code estado = estado.avanzarA(X); return;}, arrastre de los pasos 1 a 7): en los dos, después de asignar el
     * estado el método termina.
     */
    private static boolean isLastStatement(Node assignment, BlockStmt body) {
        return assignment.getParentNode().filter(ExpressionStmt.class::isInstance)
                .filter(statement -> body.getStatements().getLast().filter(last -> last == statement).isPresent()
                        || followedByBareReturn((ExpressionStmt) statement))
                .isPresent();
    }

    /** Si la sentencia está en un bloque y la siguiente es {@code return;}. */
    private static boolean followedByBareReturn(ExpressionStmt statement) {
        if (!(statement.getParentNode().orElse(null) instanceof BlockStmt block)) {
            return false;
        }
        int index = block.getStatements().indexOf(statement);
        return index + 1 < block.getStatements().size() && block.getStatement(index + 1) instanceof ReturnStmt returned
                && returned.getExpression().isEmpty();
    }

    /** Los nombres que el método declara (parámetros, locales, variables de patrón y de lambda): no son campos. */
    private static Set<String> localNames(MethodDeclaration method, Iterable<BlockStmt> bodies) {
        Set<String> names = new LinkedHashSet<>();
        method.getParameters().forEach(parameter -> names.add(parameter.getNameAsString()));
        for (BlockStmt body : bodies) {
            body.findAll(VariableDeclarator.class).forEach(variable -> names.add(variable.getNameAsString()));
            body.findAll(Parameter.class).forEach(parameter -> names.add(parameter.getNameAsString()));
            body.findAll(com.github.javaparser.ast.expr.PatternExpr.class).forEach(pattern -> pattern
                    .findAll(com.github.javaparser.ast.expr.TypePatternExpr.class)
                    .forEach(typePattern -> names.add(typePattern.getNameAsString())));
        }
        return names;
    }
}
