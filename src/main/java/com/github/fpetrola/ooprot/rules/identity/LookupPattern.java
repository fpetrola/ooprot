package com.github.fpetrola.ooprot.rules.identity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.parser.SnapshotTypeSolver;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.BreakStmt;
import com.github.javaparser.ast.stmt.ContinueStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * El patrón {@code valor recibido → búsqueda del objeto → mensaje al objeto encontrado} (mcp1.md §5; plan §8.6 C2) en
 * un método: una colección de conceptos o roles se filtra o se recorre comparando por igualdad algo del elemento con
 * un valor que llega por parámetro, y al elegido se le habla, se lo devuelve, se lo guarda o se lo pasa.
 *
 * <p>Sigue dos flujos por las locales del método (D-130):
 * <ul>
 * <li><b>valor</b>: los parámetros, las locales asignadas desde ellos ({@code Legajo buscado = legajo;}), la variable de
 *     un {@code for} o de un {@code forEach} sobre un parámetro, {@code new T(valor)} y un valor lavado por un método
 *     propio ({@code mismo(legajo)}). Una variable que se incrementa es un cursor, no un valor.</li>
 * <li><b>elemento</b>: la variable de un {@code for} mejorado, el parámetro de una lambda, una local declarada dentro de
 *     un recorrido o reasignada en un {@code while} ({@code while (!c.tiene(id)) c = it.next();}), {@code lista.get(i)}
 *     con el índice de un {@code for} clásico; usarlo es hablarle, devolverlo, asignarlo ({@code elegido = c}) o
 *     pasarlo.</li>
 * </ul>
 *
 * <p>Las comparaciones: la igualdad directa ({@code equals}, {@code ==}, {@code compareTo(...) == 0}, {@code == false}),
 * un mensaje del elemento que hace eso con lo que recibe (en cualquier {@code return} o condición de su cuerpo, con
 * argumentos de más, o en los implementadores si es el mensaje de un rol), el valor que le pregunta al elemento
 * ({@code carnet.esDe(c)}, {@code filter(carnet::esDe)}), una lambda de bloque y {@code Boolean.valueOf(...)}.
 *
 * <p>Las formas: {@code filter}, {@code dropWhile} y {@code takeWhile} sobre conceptos, salvo que terminen en una
 * pregunta de existencia o un conteo ({@code anyMatch}, {@code noneMatch}, {@code count}, {@code isPresent},
 * {@code isEmpty}, {@code size}) sin un {@code peek} antes; {@code removeIf}; el {@code if} cuya rama usa al elemento, cuyo
 * {@code else} lo usa, o cuya rama sale ({@code continue}, {@code return}...) y el resto del recorrido lo usa; el ternario
 * dentro de un recorrido que usa al elemento; el {@code while} que avanza hasta encontrarlo; y el elemento elegido por un
 * índice entero recibido.
 *
 * <p>No lo son: el filtro por comportamiento ({@code o.aplicaA(carrito)}, que calcula), la selección que no depende de
 * un valor recibido de identidad ({@code getLast()}, {@code filter(o -> o.vigente())}, una fecha), preguntar si existe o
 * contar, la igualdad con un objeto que ya se tiene ({@code o.equals(otra)}: zona gris de §8.6), la comparación por
 * orden contra un umbral ({@code o.superaA(tope)}) ni un predicado que es un rol ({@code filter(criterio::admite)}).
 */
final class LookupPattern {

    private static final Set<String> PREDICATE_CALLS = Set.of("filter", "dropWhile", "takeWhile");
    private static final Set<String> EXISTENCE_OR_COUNT = Set.of("anyMatch", "noneMatch", "count", "isPresent",
            "isEmpty", "size", "hasNext");
    private static final Set<String> EQUALITY_CALLS = Set.of("equals", "equalsIgnoreCase", "contentEquals");
    private static final int MAX_DELEGATION = 3;

    /**
     * Una búsqueda encontrada: el nodo, la forma ({@code SELECTION_BY_VALUE} o {@code SELECTION_BY_POSITION}), el tipo
     * del elemento buscado y, si se sabe, el del valor con el que se lo busca.
     */
    record Lookup(Node node, String subcode, String elementType, Optional<String> valueType) {
    }

    /**
     * Los lados de una comparación: de qué nombres sale el sujeto, de cuáles el valor, si el lado del valor tiene que ser
     * de un tipo de identidad (solo en el método analizado, no en los delegados), la profundidad de la delegación y las
     * locales booleanas que se pueden reemplazar por su inicialización.
     */
    private record Sides(Set<String> subjects, Set<String> values, boolean typed, int depth,
            Map<String, Expression> aliases) {

        Sides inner(Set<String> innerSubjects, Set<String> innerValues, Map<String, Expression> innerAliases) {
            return new Sides(innerSubjects, innerValues, false, depth + 1, innerAliases);
        }

        Sides without(String alias) {
            Map<String, Expression> rest = new HashMap<>(aliases);
            rest.remove(alias);
            return new Sides(subjects, values, typed, depth, rest);
        }
    }

    private final CallableDeclaration<?> method;
    private final Set<String> values;

    LookupPattern(CallableDeclaration<?> method) {
        this.method = method;
        this.values = valuesOf(method);
    }

    /** La búsqueda por un valor recibido que hay en el método (la primera; una alcanza para rechazarlo). */
    List<Lookup> lookups() {
        if (method.getParameters().isEmpty()) {
            return List.of();
        }
        List<Optional<Lookup>> found = new ArrayList<>();
        for (MethodCallExpr call : method.findAll(MethodCallExpr.class)) {
            found.add(streamSelection(call));
            found.add(removal(call));
            found.add(positionSelection(call));
        }
        method.findAll(IfStmt.class).forEach(guard -> found.add(guardedSelection(guard)));
        method.findAll(ConditionalExpr.class).forEach(choice -> found.add(conditionalSelection(choice)));
        method.findAll(Statement.class, statement -> statement instanceof WhileStmt || statement instanceof DoStmt)
                .forEach(loop -> found.add(advancingSelection(loop)));
        return found.stream().flatMap(Optional::stream).findFirst().map(List::of).orElse(List.of());
    }

    // --- flujo de los valores ---

    /** Los parámetros y lo que sale de ellos por las locales, hasta un punto fijo. */
    private static Set<String> valuesOf(CallableDeclaration<?> method) {
        Set<String> values = new HashSet<>();
        method.getParameters().forEach(parameter -> values.add(parameter.getNameAsString()));
        Set<String> cursors = cursorsOf(method);
        boolean grew = true;
        while (grew) {
            int before = values.size();
            for (VariableDeclarator variable : method.findAll(VariableDeclarator.class)) {
                if (!cursors.contains(variable.getNameAsString())
                        && variable.getInitializer().filter(init -> rootIs(init, values)).isPresent()) {
                    values.add(variable.getNameAsString());
                }
            }
            for (AssignExpr assignment : method.findAll(AssignExpr.class)) {
                if (assignment.getOperator() == AssignExpr.Operator.ASSIGN
                        && assignment.getTarget() instanceof NameExpr target
                        && !cursors.contains(target.getNameAsString()) && rootIs(assignment.getValue(), values)) {
                    values.add(target.getNameAsString());
                }
            }
            for (ForEachStmt loop : method.findAll(ForEachStmt.class)) {
                if (rootIs(loop.getIterable(), values)) {
                    loop.getVariable().getVariables().forEach(variable -> values.add(variable.getNameAsString()));
                }
            }
            for (MethodCallExpr call : method.findAll(MethodCallExpr.class)) {
                if (call.getNameAsString().equals("forEach") && call.getScope().filter(scope -> rootIs(scope, values))
                        .isPresent() && call.getArguments().size() == 1 && call.getArgument(0) instanceof LambdaExpr lambda) {
                    lambda.getParameters().forEach(parameter -> values.add(parameter.getNameAsString()));
                }
            }
            grew = values.size() > before;
        }
        return values;
    }

    /** Las variables que se incrementan o se acumulan: un cursor ({@code i++}, {@code i += paso}) no es un valor. */
    private static Set<String> cursorsOf(CallableDeclaration<?> method) {
        Set<String> cursors = new HashSet<>();
        method.findAll(UnaryExpr.class, unary -> unary.getOperator().isPostfix()
                || unary.getOperator() == UnaryExpr.Operator.PREFIX_INCREMENT
                || unary.getOperator() == UnaryExpr.Operator.PREFIX_DECREMENT).forEach(unary -> {
                    if (unary.getExpression() instanceof NameExpr name) {
                        cursors.add(name.getNameAsString());
                    }
                });
        method.findAll(AssignExpr.class, assignment -> assignment.getOperator() != AssignExpr.Operator.ASSIGN)
                .forEach(assignment -> {
                    if (assignment.getTarget() instanceof NameExpr name) {
                        cursors.add(name.getNameAsString());
                    }
                });
        return cursors;
    }

    // --- formas ---

    /** {@code coleccion.stream().filter(e -> <identidad>)...} (o {@code dropWhile}, {@code takeWhile}) con un uso. */
    private Optional<Lookup> streamSelection(MethodCallExpr call) {
        if (!PREDICATE_CALLS.contains(call.getNameAsString()) || call.getArguments().size() != 1
                || call.getScope().isEmpty()) {
            return Optional.empty();
        }
        Optional<String> element = DomainTypes.of(call.getScope().get()).flatMap(DomainTypes::elementOf)
                .filter(DomainTypes::isReferenceObject).map(ResolvedType::describe);
        if (element.isEmpty() || !takesOneAndUsesIt(call) || !predicateIsIdentity(call.getArgument(0))) {
            return Optional.empty();
        }
        return Optional.of(lookup(call, "SELECTION_BY_VALUE", element.get()));
    }

    /**
     * Lo filtrado se usa (D-130, invierte el criterio anterior): solo se acepta si la cadena termina en una pregunta de
     * existencia o un conteo y no pasa antes por un {@code peek}.
     */
    private static boolean takesOneAndUsesIt(MethodCallExpr filter) {
        Node current = filter;
        boolean peeks = false;
        while (current.getParentNode().orElse(null) instanceof MethodCallExpr parent
                && parent.getScope().isPresent() && parent.getScope().get() == current) {
            String name = parent.getNameAsString();
            if (name.equals("peek")) {
                peeks = true;
            }
            if (EXISTENCE_OR_COUNT.contains(name)) {
                return peeks;
            }
            current = parent;
        }
        return true;
    }

    /** {@code coleccion.removeIf(e -> <identidad>)}: dar de baja por un valor recibido es buscar por identidad. */
    private Optional<Lookup> removal(MethodCallExpr call) {
        if (!call.getNameAsString().equals("removeIf") || call.getArguments().size() != 1 || call.getScope().isEmpty()) {
            return Optional.empty();
        }
        Optional<String> element = DomainTypes.of(call.getScope().get()).flatMap(DomainTypes::elementOf)
                .filter(DomainTypes::isReferenceObject).map(ResolvedType::describe);
        if (element.isPresent() && predicateIsIdentity(call.getArgument(0))) {
            return Optional.of(lookup(call, "SELECTION_BY_VALUE", element.get()));
        }
        return Optional.empty();
    }

    /**
     * Un predicado de identidad: una lambda de un parámetro (de expresión o de bloque, con sus locales) que compara al
     * elemento con un valor, o una referencia a un método de un valor de identidad que le pregunta al elemento
     * ({@code carnet::esDe}, E-136).
     */
    private boolean predicateIsIdentity(Expression predicate) {
        if (predicate instanceof LambdaExpr lambda && lambda.getParameters().size() == 1) {
            String subject = lambda.getParameter(0).getNameAsString();
            Sides sides = new Sides(Set.of(subject), values, true, 0, aliasesIn(lambda.getBody()));
            return expressionsOf(lambda).stream().anyMatch(expression -> isIdentity(expression, sides));
        }
        if (predicate instanceof MethodReferenceExpr reference && rootIs(reference.getScope(), values)
                && DomainTypes.of(reference.getScope()).filter(DomainTypes::isIdentityValue).isPresent()) {
            return implementationsOf(resolved(reference)).stream().anyMatch(declaration -> declaration.getParameters()
                    .size() == 1 && bodyIsIdentity(declaration, new Sides(Set.of(declaration.getParameter(0)
                            .getNameAsString()), ownState(declaration), false, 1, aliasesIn(declaration))));
        }
        return false;
    }

    /**
     * Un {@code if} que compara un elemento con un valor recibido: su rama usa al elemento, su {@code else} lo usa, o su
     * rama sale y el resto del recorrido lo usa (la guarda negada con {@code continue}, E-130).
     */
    private Optional<Lookup> guardedSelection(IfStmt guard) {
        for (Map.Entry<String, String> subject : elementsAround(guard, guard.getCondition()).entrySet()) {
            String name = subject.getKey();
            if (!isIdentity(guard.getCondition(), sides(name))) {
                continue;
            }
            boolean uses = usesTheElement(guard.getThenStmt(), name)
                    || guard.getElseStmt().filter(otherwise -> usesTheElement(otherwise, name)).isPresent()
                    || exits(guard.getThenStmt()) && followingUse(guard, name);
            if (uses) {
                return Optional.of(lookup(guard, "SELECTION_BY_VALUE", subject.getValue()));
            }
        }
        return Optional.empty();
    }

    /** El ternario que decide por identidad dentro de un recorrido que usa al elemento (E-141). */
    private Optional<Lookup> conditionalSelection(ConditionalExpr choice) {
        Optional<BlockStmt> block = choice.findAncestor(BlockStmt.class);
        if (block.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> subject : elementsAround(choice, choice.getCondition()).entrySet()) {
            if (isIdentity(choice.getCondition(), sides(subject.getKey()))
                    && usesTheElement(block.get(), subject.getKey())) {
                return Optional.of(lookup(choice, "SELECTION_BY_VALUE", subject.getValue()));
            }
        }
        return Optional.empty();
    }

    /** {@code while (!c.tiene(id)) { c = it.next(); } c.comprar(libro);}: avanzar hasta encontrarlo (E-141). */
    private Optional<Lookup> advancingSelection(Statement loop) {
        Expression condition = loop instanceof WhileStmt whileLoop ? whileLoop.getCondition()
                : ((DoStmt) loop).getCondition();
        Statement body = loop instanceof WhileStmt whileLoop ? whileLoop.getBody() : ((DoStmt) loop).getBody();
        for (NameExpr name : condition.findAll(NameExpr.class)) {
            String subject = name.getNameAsString();
            boolean advanced = !body.findAll(AssignExpr.class, assignment -> assignment.getTarget() instanceof NameExpr
                    target && target.getNameAsString().equals(subject)).isEmpty();
            Optional<ResolvedType> type = DomainTypes.of(name).filter(DomainTypes::isReferenceObject);
            if (advanced && type.isPresent() && isIdentity(condition, sides(subject)) && followingUse(loop, subject)) {
                return Optional.of(lookup(loop, "SELECTION_BY_VALUE", type.get().describe()));
            }
        }
        return Optional.empty();
    }

    /** {@code lista.get(posicion)} con {@code posicion} un valor entero recibido, y al elegido se lo usa. */
    private Optional<Lookup> positionSelection(MethodCallExpr call) {
        if (!call.getNameAsString().equals("get") || call.getArguments().size() != 1 || call.getScope().isEmpty()) {
            return Optional.empty();
        }
        Expression index = call.getArgument(0);
        List<NameExpr> names = index.findAll(NameExpr.class);
        boolean fromValue = !names.isEmpty() && names.stream().allMatch(name -> values.contains(name.getNameAsString()))
                && index.findAll(MethodCallExpr.class).isEmpty();
        if (!fromValue || DomainTypes.of(index).filter(DomainTypes::isIntegral).isEmpty()) {
            return Optional.empty();
        }
        Optional<String> element = DomainTypes.of(call.getScope().get()).filter(DomainTypes::isList)
                .flatMap(DomainTypes::elementOf).filter(DomainTypes::isReferenceObject).map(ResolvedType::describe);
        Node parent = call.getParentNode().orElse(null);
        boolean used = parent instanceof MethodCallExpr outer && (outer.getScope().filter(scope -> scope == call).isPresent()
                || outer.getArguments().stream().anyMatch(argument -> argument == call))
                || parent instanceof ReturnStmt || parent instanceof VariableDeclarator
                || parent instanceof AssignExpr assignment && assignment.getValue() == call;
        return used && element.isPresent() ? Optional.of(lookup(call, "SELECTION_BY_POSITION", element.get()))
                : Optional.empty();
    }

    private Lookup lookup(Node node, String subcode, String elementType) {
        Optional<String> valueType = node.findAll(NameExpr.class).stream()
                .filter(name -> values.contains(name.getNameAsString())).map(DomainTypes::of).flatMap(Optional::stream)
                .filter(DomainTypes::isIdentityValue).findFirst().map(ResolvedType::describe);
        return new Lookup(node, subcode, elementType, valueType);
    }

    private Sides sides(String subject) {
        return new Sides(Set.of(subject), values, true, 0, Map.of());
    }

    // --- el elemento ---

    /**
     * Los elementos de colección que la condición puede estar mirando, con su tipo: la variable de un {@code for}
     * mejorado, el parámetro de una lambda, una local declarada dentro de un recorrido o {@code lista.get(i)} con
     * {@code i} la variable de un {@code for} clásico; siempre de un concepto o rol.
     */
    private Map<String, String> elementsAround(Node anchor, Expression condition) {
        Map<String, String> elements = new LinkedHashMap<>();
        Node current = anchor;
        while (current.getParentNode().isPresent() && current != method) {
            Node parent = current.getParentNode().get();
            if (parent instanceof ForEachStmt loop && current == loop.getBody()) {
                loop.getVariable().getVariables().forEach(variable -> DomainTypes.of(variable.getType())
                        .or(() -> DomainTypes.of(loop.getIterable()).flatMap(DomainTypes::elementOf))
                        .filter(DomainTypes::isReferenceObject)
                        .ifPresent(type -> elements.put(variable.getNameAsString(), type.describe())));
            }
            if (parent instanceof LambdaExpr lambda) {
                lambda.getParameters().forEach(parameter -> lambda.getBody().findAll(NameExpr.class).stream()
                        .filter(name -> name.getNameAsString().equals(parameter.getNameAsString())).findFirst()
                        .flatMap(DomainTypes::of).filter(DomainTypes::isReferenceObject)
                        .ifPresent(type -> elements.put(parameter.getNameAsString(), type.describe())));
            }
            if (parent instanceof ForStmt classic) {
                Set<String> indexes = new HashSet<>();
                classic.getInitialization().forEach(init -> init.findAll(VariableDeclarator.class)
                        .forEach(variable -> indexes.add(variable.getNameAsString())));
                condition.findAll(MethodCallExpr.class).stream()
                        .filter(call -> call.getNameAsString().equals("get") && call.getArguments().size() == 1
                                && call.getArgument(0) instanceof NameExpr index && indexes.contains(index.getNameAsString()))
                        .forEach(call -> call.getScope().flatMap(DomainTypes::of).filter(DomainTypes::isList)
                                .flatMap(DomainTypes::elementOf).filter(DomainTypes::isReferenceObject)
                                .ifPresent(type -> elements.put(call.toString(), type.describe())));
            }
            if (isLoopBody(parent, current)) {
                current.findAll(VariableDeclarator.class).stream()
                        .filter(variable -> variable.findAncestor(LambdaExpr.class).isEmpty()
                                || variable.findAncestor(LambdaExpr.class).get().isAncestorOf(anchor))
                        .forEach(variable -> DomainTypes.of(variable.getType()).filter(DomainTypes::isReferenceObject)
                                .ifPresent(type -> elements.put(variable.getNameAsString(), type.describe())));
            }
            current = parent;
        }
        return elements;
    }

    private static boolean isLoopBody(Node parent, Node child) {
        return parent instanceof WhileStmt loop && loop.getBody() == child
                || parent instanceof DoStmt doLoop && doLoop.getBody() == child
                || parent instanceof ForStmt classic && classic.getBody() == child;
    }

    /** El código le habla al elemento, lo devuelve, lo asigna ({@code elegido = c}) o lo pasa como argumento. */
    private static boolean usesTheElement(Node code, String subject) {
        Set<String> subjects = Set.of(subject);
        boolean returns = code.findAll(ReturnStmt.class).stream().anyMatch(returned -> returned.getExpression()
                .filter(expression -> rootIs(expression, subjects)).isPresent());
        boolean sends = code.findAll(MethodCallExpr.class).stream().anyMatch(call -> call.getScope()
                .filter(scope -> rootIs(scope, subjects)).isPresent()
                || call.getArguments().stream().anyMatch(argument -> isExactly(argument, subject)));
        boolean keeps = code.findAll(AssignExpr.class).stream().anyMatch(assignment -> isExactly(assignment.getValue(), subject))
                || code.findAll(VariableDeclarator.class).stream().anyMatch(variable -> variable.getInitializer()
                        .filter(init -> isExactly(init, subject)).isPresent());
        return returns || sends || keeps;
    }

    private static boolean isExactly(Expression expression, String subject) {
        return unwrapped(expression).toString().equals(subject);
    }

    /** Si la sentencia sale del recorrido o del método ({@code continue}, {@code break}, {@code return}, {@code throw}). */
    private static boolean exits(Statement statement) {
        if (statement instanceof BlockStmt block) {
            return !block.getStatements().isEmpty() && exits(block.getStatement(block.getStatements().size() - 1));
        }
        return statement instanceof ContinueStmt || statement instanceof BreakStmt || statement instanceof ReturnStmt
                || statement instanceof ThrowStmt;
    }

    /** Las sentencias que siguen en el mismo bloque usan al elemento. */
    private static boolean followingUse(Statement statement, String subject) {
        if (!(statement.getParentNode().orElse(null) instanceof BlockStmt block)) {
            return false;
        }
        NodeList<Statement> statements = block.getStatements();
        int position = statements.indexOf(statement);
        for (int following = position + 1; following < statements.size(); following++) {
            if (usesTheElement(statements.get(following), subject)) {
                return true;
            }
        }
        return false;
    }

    // --- la comparación ---

    /**
     * Si la expresión compara por igualdad algo que sale de los sujetos con algo que sale de los valores, o le pide a un
     * sujeto un mensaje que hace eso con lo que recibe, o le pide a un valor un mensaje que hace eso con el sujeto. En el
     * método analizado, el lado del valor tiene que ser un valor de identidad (texto, entero, {@code UUID},
     * {@code Object}, {@code Comparable}, value object del dominio): la igualdad con un concepto que ya se tiene no es
     * buscar por id.
     */
    private static boolean isIdentity(Expression expression, Sides sides) {
        Expression current = unwrapped(expression);
        if (current instanceof NameExpr name && sides.aliases().containsKey(name.getNameAsString())) {
            return isIdentity(sides.aliases().get(name.getNameAsString()), sides.without(name.getNameAsString()));
        }
        if (current instanceof UnaryExpr unary && unary.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT) {
            return isIdentity(unary.getExpression(), sides);
        }
        if (current instanceof ConditionalExpr choice) {
            return isIdentity(choice.getCondition(), sides) || isIdentity(choice.getThenExpr(), sides)
                    || isIdentity(choice.getElseExpr(), sides);
        }
        if (current instanceof BinaryExpr binary) {
            return switch (binary.getOperator()) {
                case AND, OR -> isIdentity(binary.getLeft(), sides) || isIdentity(binary.getRight(), sides);
                case EQUALS, NOT_EQUALS -> isBoolean(binary.getLeft()) ? isIdentity(binary.getRight(), sides)
                        : isBoolean(binary.getRight()) ? isIdentity(binary.getLeft(), sides)
                        : compares(binary.getLeft(), binary.getRight(), sides)
                                || comparesToZero(binary.getLeft(), binary.getRight(), sides)
                                || comparesToZero(binary.getRight(), binary.getLeft(), sides);
                default -> false;
            };
        }
        if (current instanceof MethodCallExpr call) {
            Optional<Expression> wrapped = booleanWrapped(call);
            if (wrapped.isPresent()) {
                return isIdentity(wrapped.get(), sides);
            }
            if (EQUALITY_CALLS.contains(call.getNameAsString())) {
                if (call.getArguments().size() == 1 && call.getScope().isPresent()) {
                    return compares(call.getScope().get(), call.getArgument(0), sides);
                }
                if (call.getArguments().size() == 2) {
                    return compares(call.getArgument(0), call.getArgument(1), sides);
                }
                return false;
            }
            return delegatesIdentity(call, sides) || asksTheValue(call, sides);
        }
        return false;
    }

    private static boolean isBoolean(Expression expression) {
        Expression current = unwrapped(expression);
        return current instanceof BooleanLiteralExpr || current instanceof FieldAccessExpr access
                && access.getScope().toString().equals("Boolean")
                && (access.getNameAsString().equals("TRUE") || access.getNameAsString().equals("FALSE"));
    }

    /** {@code Boolean.valueOf(x)}, {@code x.booleanValue()}, {@code Boolean.TRUE.equals(x)}: la misma condición x. */
    private static Optional<Expression> booleanWrapped(MethodCallExpr call) {
        if (call.getNameAsString().equals("valueOf") && call.getArguments().size() == 1
                && call.getScope().filter(scope -> scope.toString().equals("Boolean")).isPresent()) {
            return Optional.of(call.getArgument(0));
        }
        if (call.getNameAsString().equals("booleanValue") && call.getArguments().isEmpty()) {
            return call.getScope();
        }
        if (call.getNameAsString().equals("equals") && call.getArguments().size() == 1
                && call.getScope().filter(LookupPattern::isBoolean).isPresent()) {
            return Optional.of(call.getArgument(0));
        }
        return Optional.empty();
    }

    /** {@code a.compareTo(b) == 0} y {@code Objects.compare(a, b, c) == 0}: la igualdad escrita como orden. */
    private static boolean comparesToZero(Expression call, Expression zero, Sides sides) {
        if (!(unwrapped(zero) instanceof IntegerLiteralExpr literal) || !literal.getValue().equals("0")
                || !(unwrapped(call) instanceof MethodCallExpr comparison)) {
            return false;
        }
        if (comparison.getNameAsString().equals("compareTo") && comparison.getArguments().size() == 1
                && comparison.getScope().isPresent()) {
            return compares(comparison.getScope().get(), comparison.getArgument(0), sides);
        }
        return comparison.getNameAsString().equals("compare") && comparison.getArguments().size() >= 2
                && compares(comparison.getArgument(0), comparison.getArgument(1), sides);
    }

    private static boolean compares(Expression left, Expression right, Sides sides) {
        return comparesOneWay(left, right, sides) || comparesOneWay(right, left, sides);
    }

    private static boolean comparesOneWay(Expression subjectSide, Expression valueSide, Sides sides) {
        if (!rootIs(subjectSide, sides.subjects()) || !rootIs(valueSide, sides.values())
                || rootIs(valueSide, sides.subjects())) {
            return false;
        }
        return !sides.typed() || isIdentityTyped(valueSide);
    }

    private static boolean isIdentityTyped(Expression expression) {
        return DomainTypes.of(expression).filter(DomainTypes::isIdentityValue).isPresent();
    }

    /**
     * {@code sujeto.mensaje(..., valor, ...)} cuyo método en el dominio compara sus campos con los parámetros que reciben
     * valores (en cualquier {@code return} o condición del cuerpo, E-137), con argumentos de más (E-139); si es el mensaje
     * de un rol, en todos sus implementadores (E-138).
     */
    private static boolean delegatesIdentity(MethodCallExpr call, Sides sides) {
        if (sides.depth() >= MAX_DELEGATION || call.getScope().isEmpty() || !rootIs(call.getScope().get(), sides.subjects())
                || call.getArguments().isEmpty()) {
            return false;
        }
        List<Integer> bound = new ArrayList<>();
        for (int position = 0; position < call.getArguments().size(); position++) {
            Expression argument = call.getArgument(position);
            if (rootIs(argument, sides.values()) && !rootIs(argument, sides.subjects())
                    && (!sides.typed() || isIdentityTyped(argument))) {
                bound.add(position);
            }
        }
        if (bound.isEmpty()) {
            return false;
        }
        List<MethodDeclaration> implementations = implementationsOf(resolved(call));
        return !implementations.isEmpty() && implementations.stream().allMatch(declaration -> {
            Set<String> parameters = parametersAt(declaration, bound);
            return !parameters.isEmpty() && bodyIsIdentity(declaration, sides.inner(ownState(declaration), parameters,
                    aliasesIn(declaration)));
        });
    }

    /**
     * {@code valor.mensaje(sujeto)} cuyo método compara los campos del valor con el sujeto que recibe: el id que le
     * pregunta al elemento ({@code carnet.esDe(c)}, E-136).
     */
    private static boolean asksTheValue(MethodCallExpr call, Sides sides) {
        if (sides.depth() >= MAX_DELEGATION || call.getScope().isEmpty() || !rootIs(call.getScope().get(), sides.values())
                || rootIs(call.getScope().get(), sides.subjects())
                || sides.typed() && !isIdentityTyped(call.getScope().get())) {
            return false;
        }
        List<Integer> bound = new ArrayList<>();
        for (int position = 0; position < call.getArguments().size(); position++) {
            if (rootIs(call.getArgument(position), sides.subjects())) {
                bound.add(position);
            }
        }
        if (bound.isEmpty()) {
            return false;
        }
        return implementationsOf(resolved(call)).stream().anyMatch(declaration -> {
            Set<String> parameters = parametersAt(declaration, bound);
            return !parameters.isEmpty() && bodyIsIdentity(declaration, sides.inner(parameters, ownState(declaration),
                    aliasesIn(declaration)));
        });
    }

    /** Algún {@code return} o alguna condición del cuerpo compara los lados. */
    private static boolean bodyIsIdentity(MethodDeclaration declaration, Sides sides) {
        if (declaration.getBody().isEmpty()) {
            return false;
        }
        List<Expression> candidates = new ArrayList<>();
        BlockStmt body = declaration.getBody().get();
        body.findAll(ReturnStmt.class).forEach(returned -> returned.getExpression().ifPresent(candidates::add));
        body.findAll(IfStmt.class).forEach(guard -> candidates.add(guard.getCondition()));
        body.findAll(ConditionalExpr.class).forEach(choice -> candidates.add(choice.getCondition()));
        return candidates.stream().filter(candidate -> !(unwrapped(candidate) instanceof LiteralExpr))
                .anyMatch(candidate -> isIdentity(candidate, sides));
    }

    private static Set<String> parametersAt(MethodDeclaration declaration, List<Integer> positions) {
        Set<String> names = new HashSet<>();
        positions.stream().filter(position -> position < declaration.getParameters().size())
                .forEach(position -> names.add(declaration.getParameter(position).getNameAsString()));
        return names;
    }

    /** Los campos del tipo que declara el método que no tapa un parámetro, y {@code this}. */
    private static Set<String> ownState(MethodDeclaration declaration) {
        Set<String> fields = declaration.findAncestor(TypeDeclaration.class)
                .map(owner -> fieldsOf((TypeDeclaration<?>) owner)).orElseGet(HashSet::new);
        declaration.getParameters().forEach(parameter -> fields.remove(parameter.getNameAsString()));
        fields.add("this");
        return fields;
    }

    private static Optional<ResolvedMethodDeclaration> resolved(MethodCallExpr call) {
        try {
            return Optional.of(call.resolve());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Optional<ResolvedMethodDeclaration> resolved(MethodReferenceExpr reference) {
        try {
            return Optional.of(reference.resolve());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * El método del dominio con cuerpo; si es abstracto (el mensaje de un rol), las versiones de sus implementadores en
     * la foto (D-134). Vacío si no es del dominio.
     */
    private static List<MethodDeclaration> implementationsOf(Optional<ResolvedMethodDeclaration> resolved) {
        Optional<MethodDeclaration> declaration = resolved.flatMap(method -> {
            try {
                return method.toAst().filter(MethodDeclaration.class::isInstance).map(MethodDeclaration.class::cast);
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        });
        if (declaration.isEmpty()) {
            return List.of();
        }
        if (declaration.get().getBody().isPresent()) {
            return List.of(declaration.get());
        }
        Optional<TypeDeclaration<?>> role = declaration.get().findAncestor(TypeDeclaration.class).map(owner -> owner);
        if (role.isEmpty()) {
            return List.of();
        }
        String roleName = role.get().getNameAsString();
        String selector = declaration.get().getNameAsString();
        int arity = declaration.get().getParameters().size();
        List<MethodDeclaration> implementations = new ArrayList<>();
        SnapshotTypeSolver.domainOf(role.get()).forEach(unit -> unit.findAll(TypeDeclaration.class).forEach(type -> {
            if (implementsRole(type, roleName)) {
                ((TypeDeclaration<?>) type).getMethodsByName(selector).stream()
                        .filter(method -> method.getParameters().size() == arity && method.getBody().isPresent())
                        .forEach(implementations::add);
            }
        }));
        return implementations;
    }

    private static boolean implementsRole(TypeDeclaration<?> type, String roleName) {
        List<ClassOrInterfaceType> supertypes = new ArrayList<>();
        if (type instanceof ClassOrInterfaceDeclaration declaration && !declaration.isInterface()) {
            supertypes.addAll(declaration.getImplementedTypes());
            supertypes.addAll(declaration.getExtendedTypes());
        } else if (type instanceof RecordDeclaration record) {
            supertypes.addAll(record.getImplementedTypes());
        } else if (type instanceof EnumDeclaration enumeration) {
            supertypes.addAll(enumeration.getImplementedTypes());
        }
        return supertypes.stream().anyMatch(supertype -> supertype.getNameAsString().equals(roleName));
    }

    private static Set<String> fieldsOf(TypeDeclaration<?> owner) {
        Set<String> fields = new HashSet<>();
        for (FieldDeclaration field : owner.getFields()) {
            if (!field.isStatic()) {
                field.getVariables().forEach(variable -> fields.add(variable.getNameAsString()));
            }
        }
        if (owner instanceof RecordDeclaration record) {
            record.getParameters().forEach(parameter -> fields.add(parameter.getNameAsString()));
        }
        return fields;
    }

    /** Las locales del cuerpo con su inicialización, para seguir {@code boolean es = c.tiene(id); return es;}. */
    private static Map<String, Expression> aliasesIn(Node body) {
        Map<String, Expression> aliases = new HashMap<>();
        body.findAll(VariableDeclarator.class).forEach(variable -> variable.getInitializer()
                .ifPresent(init -> aliases.put(variable.getNameAsString(), init)));
        return aliases;
    }

    /**
     * Si la expresión sale de uno de los nombres: {@code c}, {@code c.x()}, {@code c.f.y()}, {@code (c)}, {@code this.f};
     * un objeto armado con ellos ({@code new Credencial(usuario, clave)}: el valor recibido, envuelto); o un mensaje
     * propio que solo los recibe ({@code mismo(legajo)}: el valor lavado, E-139).
     */
    private static boolean rootIs(Expression expression, Set<String> names) {
        Expression current = unwrapped(expression);
        while (true) {
            if (names.contains(current.toString())) {
                return true;
            }
            if (current instanceof MethodCallExpr call && call.getScope().isPresent()) {
                current = unwrapped(call.getScope().get());
            } else if (current instanceof FieldAccessExpr access) {
                if (access.getScope() instanceof ThisExpr && names.contains(access.getNameAsString())) {
                    return true;
                }
                current = unwrapped(access.getScope());
            } else {
                break;
            }
        }
        boolean wraps = current instanceof ObjectCreationExpr creation && creation.getAnonymousClassBody().isEmpty()
                || current instanceof MethodCallExpr own && own.getScope().isEmpty();
        if (wraps) {
            NodeList<Expression> arguments = current instanceof ObjectCreationExpr creation ? creation.getArguments()
                    : ((MethodCallExpr) current).getArguments();
            boolean someName = false;
            for (Expression argument : arguments) {
                if (rootIs(argument, names)) {
                    someName = true;
                } else if (!(argument instanceof LiteralExpr)) {
                    return false;
                }
            }
            return someName;
        }
        return current instanceof NameExpr name && names.contains(name.getNameAsString())
                || current instanceof ThisExpr && names.contains("this");
    }

    private static Expression unwrapped(Expression expression) {
        Expression current = expression;
        while (current instanceof EnclosedExpr || current instanceof CastExpr) {
            current = current instanceof EnclosedExpr enclosed ? enclosed.getInner() : ((CastExpr) current).getExpression();
        }
        return current;
    }

    /** Las expresiones que decide una lambda: la de una lambda de expresión, o cada {@code return} de una de bloque. */
    private static List<Expression> expressionsOf(LambdaExpr lambda) {
        Statement body = lambda.getBody();
        if (body instanceof ExpressionStmt expression) {
            return List.of(expression.getExpression());
        }
        List<Expression> returned = new ArrayList<>();
        body.findAll(ReturnStmt.class).forEach(each -> each.getExpression().ifPresent(returned::add));
        return returned;
    }
}
