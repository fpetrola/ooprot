package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.YieldStmt;

/**
 * Dónde puede aparecer una expresión del código de tipo sin que el cambio a objetos de estado cambie el significado
 * (revisión de los pasos 1 a 7 de la Fase 9b, lista blanca). El código es un value object con igualdad por valor; los
 * estados, objetos distintos con igualdad por identidad. Una expresión del código solo puede ser:
 * <ul>
 * <li>receptor de un mensaje del rol;</li>
 * <li>valor de un {@code return} de un método que devuelve el código, o de una asignación o declaración de una
 * variable o campo de ese tipo;</li>
 * <li>argumento de un método o constructor del dominio cuyo parámetro es del código (sus usos se revisan donde se
 * declaran);</li>
 * <li>una sentencia cuyo valor se descarta, o el receptor de la lectura del propio código ({@code otro.etapa}).</li>
 * </ul>
 * Los paréntesis, las ramas de un ternario y las de un {@code switch} de expresión heredan la posición de la expresión
 * que forman. Todo lo demás es residuo: la igualdad, el hash o el texto ({@code equals}, {@code hashCode},
 * {@code toString}, {@code ==}, {@code +}), el argumento de un método del JDK (colecciones, {@code Objects.hash},
 * {@code List.of}), una referencia a método, una lambda, un cast.
 */
public final class CodePositions {

    /** Un uso fuera de la lista: su subcódigo, el nodo que lo muestra y el motivo. */
    public record Violation(String subcode, Node node, String reason) {
    }

    /** El texto, el orden y la posición del caso; {@code name} y {@code ordinal} son los de un enum (forma B). */
    private static final Set<String> TEXT_SELECTORS = Set.of("toString", "compareTo", "name", "ordinal");

    private final String codeField;
    private final Set<String> roleSelectors;
    private final Set<String> argumentReaders;
    private final Predicate<Expression> constant;
    private final String constantComparison;
    private final BiPredicate<Node, Integer> acceptsArgument;
    private final Predicate<ReturnStmt> returnsCode;
    private final Predicate<Expression> codeTarget;
    private final Predicate<VariableDeclarator> codeDeclaration;

    /**
     * @param constant           si la expresión es una constante del código ({@code Tipo.X})
     * @param constantComparison el subcódigo de comparar con una constante
     * @param acceptsArgument    si el método o constructor ({@code MethodCallExpr} u {@code ObjectCreationExpr}) es del
     *                           dominio y su parámetro en esa posición es del código
     * @param returnsCode        si el {@code return} es de un método que devuelve el código (no de una lambda)
     * @param codeTarget         si el destino de una asignación es una variable o campo del código
     * @param codeDeclaration    si la variable declarada es del código
     */
    public CodePositions(String codeField, Set<String> roleSelectors, Set<String> argumentReaders,
            Predicate<Expression> constant, String constantComparison, BiPredicate<Node, Integer> acceptsArgument,
            Predicate<ReturnStmt> returnsCode, Predicate<Expression> codeTarget,
            Predicate<VariableDeclarator> codeDeclaration) {
        this.codeField = codeField;
        this.roleSelectors = Set.copyOf(roleSelectors);
        this.argumentReaders = Set.copyOf(argumentReaders);
        this.constant = constant;
        this.constantComparison = constantComparison;
        this.acceptsArgument = acceptsArgument;
        this.returnsCode = returnsCode;
        this.codeTarget = codeTarget;
        this.codeDeclaration = codeDeclaration;
    }

    /**
     * La lista para un cuerpo ya especializado (los casos están marcados): no hay constantes sin plegar, el destino de
     * una asignación vale si es el campo de estado o una variable local declarada con el código, y una declaración vale
     * si su tipo es el código ({@code var} no: sus usos no quedarían marcados).
     *
     * @param stateField     el campo de estado del dueño, o {@code null} dentro del código de tipo
     * @param returnsCode    si el método devuelve el código
     * @param acceptsArgument si el método o constructor es del dominio y recibe el código en esa posición
     */
    public static CodePositions inSpecializedBody(OrdinalCases cases, Set<String> roleSelectors, String stateField,
            boolean returnsCode, BiPredicate<Node, Integer> acceptsArgument, com.github.javaparser.ast.stmt.BlockStmt body) {
        String type = cases.typeName();
        Set<String> codeLocals = new java.util.HashSet<>();
        body.findAll(VariableDeclarator.class, declarator -> declarator.getType().asString().equals(type))
                .forEach(declarator -> codeLocals.add(declarator.getNameAsString()));
        Predicate<Expression> target = expression -> expression instanceof com.github.javaparser.ast.expr.NameExpr name
                && (name.getNameAsString().equals(stateField) || codeLocals.contains(name.getNameAsString()))
                || expression instanceof FieldAccessExpr access && access.getScope().isThisExpr()
                        && access.getNameAsString().equals(stateField);
        return new CodePositions(cases.codeField(), roleSelectors, cases.argumentReaderSelectors(), expression -> false,
                "CASE_COMPARISON", acceptsArgument,
                returned -> returnsCode && returned.findAncestor(LambdaExpr.class).isEmpty(),
                target, declarator -> declarator.getType().asString().equals(type));
    }

    /** Vacío si la expresión del código está en una posición de la lista. */
    public Optional<Violation> check(Expression expression) {
        Node current = position(expression);
        Node parent = current.getParentNode().orElse(null);
        return switch (parent) {
            case null -> Optional.empty();
            case MethodCallExpr call when call.getScope().filter(scope -> scope == current).isPresent() -> sentTo(call);
            case MethodCallExpr call -> argumentOf(call, call.getArguments().indexOf(current));
            case ObjectCreationExpr creation when creation.getArguments().contains(current) ->
                    acceptsArgument.test(creation, creation.getArguments().indexOf(current)) ? Optional.empty()
                            : violation("CASE_COMPARISON", creation, "guarda el caso en un objeto que no es del dominio o cuyo"
                                    + " parámetro no es del código: su igualdad o su hash pueden cambiar");
            case ReturnStmt returned -> returnsCode.test(returned) ? Optional.empty() : violation("CASE_COMPARISON",
                    returned, "devuelve el caso como algo que no es el código de tipo (otro tipo o una lambda)");
            case AssignExpr assign when assign.getTarget() == current -> Optional.empty();
            case AssignExpr assign when assign.getOperator() == AssignExpr.Operator.ASSIGN
                    && codeTarget.test(assign.getTarget()) -> Optional.empty();
            case VariableDeclarator declarator when codeDeclaration.test(declarator) -> Optional.empty();
            case ExpressionStmt statement when !(statement.getParentNode().orElse(null) instanceof LambdaExpr) ->
                    Optional.empty();
            case FieldAccessExpr access when access.getNameAsString().equals(codeField) -> Optional.empty();
            case BinaryExpr binary when binary.getOperator() == BinaryExpr.Operator.EQUALS
                    || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS ->
                    comparison(binary.getLeft(), binary.getRight(), binary);
            case BinaryExpr binary when binary.getOperator() == BinaryExpr.Operator.PLUS ->
                    violation("TEXT_OF_THE_CODE", binary, "concatena el código con un texto");
            case MethodReferenceExpr reference -> violation("CASE_COMPARISON", reference, "usa el caso en una referencia a"
                    + " método: después del cambio compilaría con otro significado");
            default -> violation("CASE_COMPARISON", parent, "usa el caso donde el cambio puede cambiar el significado (una"
                    + " lambda, un cast, un instanceof, un arreglo, un switch, una asignación a otro tipo)");
        };
    }

    /** Sube por los paréntesis, las ramas de un ternario y las de un {@code switch} de expresión. */
    private static Node position(Expression expression) {
        Node current = expression;
        while (true) {
            Node parent = current.getParentNode().orElse(null);
            if (parent instanceof EnclosedExpr) {
                current = parent;
            } else if (parent instanceof ConditionalExpr conditional && conditional.getCondition() != current) {
                current = parent;
            } else if (parent instanceof ExpressionStmt statement && statement.getParentNode().orElse(null) instanceof SwitchEntry entry
                    && entry.getType() == SwitchEntry.Type.EXPRESSION && entry.getParentNode().orElse(null) instanceof SwitchExpr arms) {
                current = arms;
            } else if (parent instanceof YieldStmt yield && yield.findAncestor(SwitchExpr.class).isPresent()) {
                current = yield.findAncestor(SwitchExpr.class).get();
            } else {
                return current;
            }
        }
    }

    private Optional<Violation> sentTo(MethodCallExpr call) {
        String selector = call.getNameAsString();
        if (selector.equals("equals") && call.getArguments().size() == 1) {
            return comparison(call.getScope().orElseThrow(), call.getArgument(0), call);
        }
        if (selector.equals("hashCode")) {
            return violation("CASE_COMPARISON", call, "usa el hash del caso: después del cambio es el de otro objeto");
        }
        if (TEXT_SELECTORS.contains(selector) && call.getArguments().size() <= 1) {
            return violation("TEXT_OF_THE_CODE", call, "usa el texto, el orden o la posición del código");
        }
        if (argumentReaders.contains(selector)) {
            return readerSend(call);
        }
        if (roleSelectors.contains(selector)) {
            return Optional.empty();
        }
        return violation("CODE_OF_ANOTHER_INSTANCE", call, "le envía al caso un mensaje que no es del rol y no se pudo"
                + " evaluar");
    }

    private Optional<Violation> argumentOf(MethodCallExpr call, int index) {
        String selector = call.getNameAsString();
        boolean objects = call.getScope().filter(scope -> scope.toString().equals("Objects")
                || scope.toString().equals("java.util.Objects")).isPresent();
        if (selector.equals("equals") && call.getArguments().size() == 1 && call.getScope().isPresent()) {
            return comparison(call.getScope().get(), call.getArgument(0), call);
        }
        if (selector.equals("equals") && objects && call.getArguments().size() == 2) {
            return comparison(call.getArgument(0), call.getArgument(1), call);
        }
        if (call.getScope().filter(scope -> scope.toString().equals("String")).isPresent()) {
            return violation("TEXT_OF_THE_CODE", call, "usa el texto del código");
        }
        if (argumentReaders.contains(selector)) {
            return readerSend(call);
        }
        return acceptsArgument.test(call, index) ? Optional.empty() : violation("CASE_COMPARISON", call, "pasa el caso a"
                + " un método que no es del dominio o cuyo parámetro no es del código (una colección, Objects.hash,"
                + " List.of): su igualdad o su hash cambian");
    }

    private Optional<Violation> readerSend(MethodCallExpr call) {
        return violation("CODE_OF_ANOTHER_INSTANCE", call, "envía un mensaje que lee el código de su argumento y no se"
                + " pudo evaluar con receptor y argumento constantes");
    }

    private Optional<Violation> comparison(Expression one, Expression other, Node node) {
        if (constant.test(one) || constant.test(other)) {
            return violation(constantComparison, node, "prueba el caso de algo que no es el campo de estado del dueño");
        }
        return violation("CASE_COMPARISON", node, "compara dos expresiones del código sin que una sea constante: después"
                + " del cambio compilaría con otro significado");
    }

    private static Optional<Violation> violation(String subcode, Node node, String reason) {
        return Optional.of(new Violation(subcode, node, reason));
    }
}
