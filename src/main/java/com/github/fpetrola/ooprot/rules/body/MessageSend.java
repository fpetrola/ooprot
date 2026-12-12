package com.github.fpetrola.ooprot.rules.body;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.metrics.AmbiguousName;
import com.github.fpetrola.ooprot.metrics.Invocation;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.ArrayAccessExpr;
import com.github.javaparser.ast.expr.ArrayCreationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SuperExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.stmt.YieldStmt;
import com.github.javaparser.resolution.declarations.ResolvedFieldDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * La procedencia ({@link ReceiverKind}) de las expresiones de un código, según la Ley de Deméter. Se
 * sigue por los tipos y el flujo, no por la sintaxis (D-050):
 * <ul>
 * <li>una variable local vale lo peor de su inicializador, de cada asignación (también a sus
 *     elementos, {@code cs[0] = x}) y, si es un contenedor del JDK, de lo que se le agrega
 *     ({@code cs.add(x)}): la cadena partida en variables es la misma cadena (E-014);</li>
 * <li>un campo propio vale lo peor de todo lo que se le asigna en el tipo (E-053);</li>
 * <li>el resultado de una llamada estática del JDK, de un contenedor ({@code List.of}, {@code Optional.of},
 *     {@code Map.entry}, un arreglo inicializado) o de un mensaje a un tipo fluido hereda lo peor de su
 *     receptor y sus argumentos; el de un {@code map} (y afines) incluye lo que devuelve la función
 *     (E-050, E-051). Una estática del dominio que recibe un objeto del dominio y no es una fábrica de su
 *     propio tipo devuelve un extraño (es un getter por otro camino);</li>
 * <li>el elemento de una colección (variable de un for-each, parámetro de una lambda que recorre un
 *     tipo fluido) vale lo que la colección; el de un {@code switch} expresión o un ternario, lo peor
 *     de sus ramas.</li>
 * </ul>
 */
final class MessageSend {

    /** Mensajes de tipos fluidos cuyo resultado incluye lo que devuelve la función que reciben. */
    private static final Set<String> MAPPING = Set.of("map", "flatMap", "mapMulti", "orElseGet", "or", "reduce",
            "compute", "computeIfAbsent", "computeIfPresent", "merge", "andThen", "compose", "thenApply", "collect",
            "mapToObj", "iterate", "generate");

    private final CodeBody body;
    private final ReceiverTypes types;
    private final Map<Node, ReceiverKind> fieldKinds = new HashMap<>();
    private final Map<Node, Node> fieldContaminations = new HashMap<>();
    private Optional<Map.Entry<TypeDeclaration<?>, String>> copiedField = Optional.empty();

    MessageSend(CodeBody body, ReceiverTypes types) {
        this.body = body;
        this.types = types;
    }

    /** La procedencia de una expresión que recibe un mensaje (o de la que sale un elemento). */
    ReceiverKind kindOf(Expression expression) {
        return kindOf(expression, new HashSet<>());
    }

    /** Si la llamada es estática: su receptor es un tipo, no un objeto. */
    boolean isStatic(MethodCallExpr call) {
        return body.resolved(call, () -> new Call(call).hasTypeAsReceiver());
    }

    /** Lo que produce aplicar una referencia a método a cada elemento: el resultado de un mensaje (extraño) o un objeto propio. */
    ReceiverKind kindOfReferenceResult(MethodReferenceExpr reference, Set<Node> visiting) {
        Expression scope = reference.getScope();
        if (scope instanceof ThisExpr || scope instanceof SuperExpr) {
            return ReceiverKind.SELF_RESULT;
        }
        if ("new".equals(reference.getIdentifier())) {
            return ReceiverKind.CREATED;
        }
        Optional<ResolvedValueDeclaration> variable = scope instanceof TypeExpr typeExpr
                ? body.resolved(typeExpr, () -> new AmbiguousName(typeExpr).variable()) : Optional.empty();
        if (variable.isPresent()) {
            return types.isFluent(body.resolved(scope, () -> variable.get().getType()))
                    ? kindOfDeclaration(scope, scope.toString(), variable.get(), visiting) : ReceiverKind.STRANGER;
        }
        if (scope instanceof TypeExpr) {
            List<ResolvedMethodDeclaration> methods = body.resolved(reference, () -> new Invocation(reference).candidates());
            boolean allStatic = methods.stream().allMatch(ResolvedMethodDeclaration::isStatic);
            return allStatic && methods.stream().noneMatch(this::receivesDomainObject) ? ReceiverKind.CREATED
                    : ReceiverKind.STRANGER;
        }
        return types.isFluent(types.typeOf(scope)) ? kindOf(scope, visiting) : ReceiverKind.STRANGER;
    }

    private ReceiverKind kindOf(Expression expression, Set<Node> visiting) {
        if (expression instanceof ThisExpr || expression instanceof SuperExpr) {
            return ReceiverKind.SELF;
        }
        if (expression instanceof EnclosedExpr enclosed) {
            return kindOf(enclosed.getInner(), visiting);
        }
        if (expression instanceof CastExpr cast) {
            return kindOf(cast.getExpression(), visiting);
        }
        if (expression instanceof AssignExpr assignment) {
            return kindOf(assignment.getValue(), visiting);
        }
        if (expression instanceof ArrayAccessExpr access) {
            return kindOf(access.getName(), visiting);
        }
        if (expression instanceof ConditionalExpr conditional) {
            return kindOf(conditional.getThenExpr(), visiting).worst(kindOf(conditional.getElseExpr(), visiting));
        }
        if (expression instanceof SwitchExpr switchExpr) {
            return kindOfSwitch(switchExpr, visiting);
        }
        if (expression instanceof ArrayCreationExpr creation) {
            return creation.getInitializer().map(values -> kindOf(values, visiting)).orElse(ReceiverKind.CREATED);
        }
        if (expression instanceof ArrayInitializerExpr values) {
            return worstOf(values.getValues(), visiting);
        }
        if (expression instanceof ObjectCreationExpr creation) {
            return kindOfCreation(creation, visiting);
        }
        if (expression instanceof NameExpr name) {
            return kindOfName(name, visiting);
        }
        if (expression instanceof FieldAccessExpr access) {
            return kindOfFieldAccess(access, visiting);
        }
        if (expression instanceof MethodCallExpr call) {
            return kindOfResult(call, visiting);
        }
        return ReceiverKind.CREATED;
    }

    /** Un {@code switch} expresión vale lo peor de lo que devuelve cada rama. */
    private ReceiverKind kindOfSwitch(SwitchExpr switchExpr, Set<Node> visiting) {
        ReceiverKind kind = ReceiverKind.CREATED;
        for (var entry : switchExpr.getEntries()) {
            if (entry.getStatements().size() == 1 && entry.getStatement(0) instanceof ExpressionStmt result) {
                kind = kind.worst(kindOf(result.getExpression(), visiting));
            }
            for (YieldStmt yield : entry.findAll(YieldStmt.class)) {
                kind = kind.worst(kindOf(yield.getExpression(), visiting));
            }
        }
        return kind;
    }

    /** Un objeto del dominio creado es propio; un contenedor del JDK creado con argumentos los contiene. */
    private ReceiverKind kindOfCreation(ObjectCreationExpr creation, Set<Node> visiting) {
        if (creation.getAnonymousClassBody().isPresent()) {
            return ReceiverKind.CREATED;
        }
        ResolvedType created = body.resolved(creation, () -> creation.getType().resolve());
        return types.isDomain(created) ? ReceiverKind.CREATED : worstOf(creation.getArguments(), visiting);
    }

    /** {@code this.f} es un campo propio; {@code Tipo.CONSTANTE}, una constante; el campo de otro objeto, un extraño. */
    private ReceiverKind kindOfFieldAccess(FieldAccessExpr access, Set<Node> visiting) {
        ResolvedValueDeclaration value = body.resolved(access, access::resolve);
        if (!value.isField()) {
            return ReceiverKind.STRANGER;
        }
        if (value.asField().isStatic()) {
            return ReceiverKind.CONSTANT;
        }
        if (access.getScope() instanceof ThisExpr || isCopiedField(access)) {
            return access.getScope() instanceof ThisExpr ? kindOfField(value.asField(), visiting) : ReceiverKind.FIELD;
        }
        return ReceiverKind.STRANGER;
    }

    /**
     * El resultado de un mensaje: a sí mismo, un resultado propio; estático, lo que corresponda a la
     * estática ({@link #kindOfStaticResult}); a un tipo fluido, lo peor del receptor y de sus argumentos;
     * a cualquier otro objeto, un extraño.
     */
    private ReceiverKind kindOfResult(MethodCallExpr call, Set<Node> visiting) {
        Optional<Expression> scope = call.getScope();
        if (scope.isEmpty() || scope.get() instanceof ThisExpr || scope.get() instanceof SuperExpr) {
            return ReceiverKind.SELF_RESULT;
        }
        if (isStatic(call)) {
            return kindOfStaticResult(call, visiting);
        }
        ReceiverKind receiver = kindOf(scope.get(), visiting);
        if (!types.isFluent(types.typeOf(scope.get()))) {
            return ReceiverKind.STRANGER;
        }
        return receiver.worst(kindOfArguments(call, visiting));
    }

    /**
     * Una estática del JDK ({@code List.of}, {@code Objects.requireNonNull}, {@code Map.entry}) hereda lo
     * peor de sus argumentos. Una del dominio que recibe un objeto del dominio (o un extraño) y no es una
     * fábrica de su propio tipo devuelve un extraño; si no, un objeto creado.
     */
    private ReceiverKind kindOfStaticResult(MethodCallExpr call, Set<Node> visiting) {
        List<ResolvedMethodDeclaration> methods = body.resolved(call, () -> new Invocation(call).candidates());
        boolean domain = methods.stream().anyMatch(method -> body.resolved(call, () -> method.declaringType().toAst())
                .isPresent());
        ReceiverKind arguments = kindOfArguments(call, visiting);
        if (!domain) {
            return arguments;
        }
        boolean factory = methods.stream().allMatch(method -> body.resolved(call, () -> method.getReturnType().isReferenceType()
                && method.getReturnType().asReferenceType().getQualifiedName().equals(method.declaringType().getQualifiedName())));
        if (factory) {
            return ReceiverKind.CREATED;
        }
        boolean receivesObject = call.getArguments().stream().anyMatch(argument -> types.isDomainObject(types.typeOf(argument)));
        return receivesObject ? ReceiverKind.STRANGER : arguments;
    }

    /** Lo peor de los argumentos; las funciones cuentan por lo que devuelven, solo en mensajes que mapean. */
    private ReceiverKind kindOfArguments(MethodCallExpr call, Set<Node> visiting) {
        boolean mapping = MAPPING.contains(call.getNameAsString()) || isStatic(call);
        ReceiverKind kind = ReceiverKind.CREATED;
        for (Expression argument : call.getArguments()) {
            if (argument instanceof LambdaExpr lambda) {
                kind = mapping ? kind.worst(kindOfLambdaResult(lambda, visiting)) : kind;
            } else if (argument instanceof MethodReferenceExpr reference) {
                kind = mapping ? kind.worst(kindOfReferenceResult(reference, visiting)) : kind;
            } else {
                kind = kind.worst(kindOf(argument, visiting));
            }
        }
        return kind;
    }

    private ReceiverKind kindOfLambdaResult(LambdaExpr lambda, Set<Node> visiting) {
        Optional<Expression> expressionBody = lambda.getExpressionBody();
        if (expressionBody.isPresent()) {
            return kindOf(expressionBody.get(), visiting);
        }
        ReceiverKind kind = ReceiverKind.CREATED;
        for (ReturnStmt returned : lambda.getBody().findAll(ReturnStmt.class)) {
            if (returned.findAncestor(LambdaExpr.class).filter(enclosing -> enclosing == lambda).isPresent()) {
                kind = kind.worst(returned.getExpression().map(value -> kindOf(value, visiting)).orElse(ReceiverKind.CREATED));
            }
        }
        return kind;
    }

    private ReceiverKind worstOf(List<Expression> expressions, Set<Node> visiting) {
        ReceiverKind kind = ReceiverKind.CREATED;
        for (Expression expression : expressions) {
            kind = kind.worst(kindOf(expression, visiting));
        }
        return kind;
    }

    private boolean receivesDomainObject(ResolvedMethodDeclaration method) {
        if (body.resolved(() -> method.declaringType().toAst()).isEmpty()) {
            return false;
        }
        for (int i = 0; i < method.getNumberOfParams(); i++) {
            int index = i;
            if (types.isDomainObject(body.resolved(() -> method.getParam(index).getType()))) {
                return true;
            }
        }
        return false;
    }

    /** La procedencia de una variable que JavaParser leyó como tipo ({@code libro::equals}, ver {@code AmbiguousName}). */
    ReceiverKind kindOfVariableNamed(Node at, ResolvedValueDeclaration declaration) {
        return kindOfDeclaration(at, declaration.getName(), declaration, new HashSet<>());
    }

    private ReceiverKind kindOfName(NameExpr name, Set<Node> visiting) {
        return kindOfDeclaration(name, name.getNameAsString(), body.resolved(name, name::resolve), visiting);
    }

    private ReceiverKind kindOfDeclaration(Node at, String nameText, ResolvedValueDeclaration declaration,
            Set<Node> visiting) {
        if (declaration.isField()) {
            return declaration.asField().isStatic() ? ReceiverKind.CONSTANT : kindOfField(declaration.asField(), visiting);
        }
        Optional<Node> declared = body.resolved(at, declaration::toAst);
        if (declared.isEmpty() || !visiting.add(declared.get())) {
            return ReceiverKind.PARAMETER;
        }
        Node node = declared.get();
        if (node instanceof VariableDeclarationExpr declarationExpr) {
            node = declarationExpr.getVariables().stream()
                    .filter(variable -> variable.getNameAsString().equals(nameText))
                    .<Node>map(variable -> variable).findFirst().orElse(node);
        }
        if (node instanceof Parameter parameter) {
            return kindOfParameter(parameter, visiting);
        }
        if (node instanceof VariableDeclarator variable) {
            return kindOfVariable(variable, visiting);
        }
        if (node instanceof TypePatternExpr pattern) {
            return kindOfPatternVariable(pattern, visiting);
        }
        return ReceiverKind.PARAMETER;
    }

    /**
     * Un campo de instancia vale lo peor de lo que se le asigna en el tipo que lo declara (inicializador,
     * asignaciones en cualquier miembro y, si es un contenedor fluido, lo que se le agrega): guardar un
     * extraño en un campo propio no lo vuelve amigo (E-053).
     */
    private ReceiverKind kindOfField(ResolvedFieldDeclaration field, Set<Node> visiting) {
        Optional<Node> declared = body.resolved(field::toAst);
        if (declared.isEmpty()) {
            return ReceiverKind.FIELD;
        }
        Node declaration = declared.get();
        if (fieldKinds.containsKey(declaration)) {
            return fieldKinds.get(declaration);
        }
        if (!visiting.add(declaration)) {
            return ReceiverKind.FIELD;
        }
        fieldKinds.put(declaration, ReceiverKind.FIELD);
        ReceiverKind kind = ReceiverKind.FIELD;
        String name = field.getName();
        if (declaration instanceof FieldDeclaration fieldDeclaration) {
            for (VariableDeclarator variable : fieldDeclaration.getVariables()) {
                if (variable.getNameAsString().equals(name) && variable.getInitializer().isPresent()) {
                    ReceiverKind initial = kindOf(variable.getInitializer().get(), visiting);
                    if (initial.isStranger()) {
                        fieldContaminations.putIfAbsent(declaration, variable);
                    }
                    kind = kind.worst(initial);
                }
            }
        }
        Optional<TypeDeclaration> owner = declaration.findAncestor(TypeDeclaration.class);
        if (owner.isPresent()) {
            kind = kind.worst(kindOfFieldStores(owner.get(), declaration, name, visiting));
        }
        fieldKinds.put(declaration, kind);
        return kind;
    }

    /** Un parámetro de método o de {@code catch} es un amigo; el de una lambda vale lo que vale la colección que recorre. */
    private ReceiverKind kindOfParameter(Parameter parameter, Set<Node> visiting) {
        if (parameter.getParentNode().filter(CatchClause.class::isInstance).isPresent()) {
            return ReceiverKind.PARAMETER;
        }
        Optional<LambdaExpr> lambda = parameter.getParentNode().filter(LambdaExpr.class::isInstance).map(LambdaExpr.class::cast);
        if (lambda.isEmpty()) {
            return ReceiverKind.PARAMETER;
        }
        return lambda.get().getParentNode().filter(MethodCallExpr.class::isInstance).map(MethodCallExpr.class::cast)
                .filter(call -> !isStatic(call))
                .flatMap(MethodCallExpr::getScope)
                .filter(scope -> !(scope instanceof ThisExpr) && !(scope instanceof SuperExpr))
                .filter(scope -> types.isFluent(types.typeOf(scope)))
                .map(scope -> kindOf(scope, visiting))
                .orElse(ReceiverKind.PARAMETER);
    }

    /**
     * Una variable local vale lo peor de su inicializador y de lo que se le guarda después; la de un
     * for-each, lo que vale la colección.
     */
    private ReceiverKind kindOfVariable(VariableDeclarator variable, Set<Node> visiting) {
        Optional<ForEachStmt> forEach = variable.getParentNode().flatMap(Node::getParentNode)
                .filter(ForEachStmt.class::isInstance).map(ForEachStmt.class::cast);
        if (forEach.isPresent()) {
            return kindOf(forEach.get().getIterable(), visiting);
        }
        ReceiverKind kind = variable.getInitializer().map(initial -> kindOf(initial, visiting)).orElse(ReceiverKind.CREATED);
        Optional<Node> scope = variable.findAncestor(Node.class,
                candidate -> candidate instanceof BodyDeclaration || candidate instanceof LambdaExpr);
        return scope.map(found -> kind.worst(kindOfStoresInto(found, variable.getNameAsString(), false, visiting)))
                .orElse(kind);
    }

    /**
     * Lo peor de lo que se guarda en un nombre dentro de un nodo: asignaciones a él o a sus elementos y
     * argumentos de los mensajes que se le mandan si es un contenedor fluido ({@code add}, {@code put}...).
     */
    /**
     * Lo peor que se guarda en un campo propio en toda la clase, recordando la primera asignación que lo
     * volvió extraño (para la evidencia). Copiar el mismo campo de otra instancia de la clase
     * ({@code this.catalogo = otro.catalogo} en un constructor de copia) no lo contamina.
     */
    private ReceiverKind kindOfFieldStores(TypeDeclaration<?> owner, Node declaration, String name, Set<Node> visiting) {
        ReceiverKind kind = ReceiverKind.CREATED;
        for (AssignExpr assignment : owner.findAll(AssignExpr.class, candidate -> targets(candidate.getTarget(), name, true))) {
            ReceiverKind stored = copying(owner, name, () -> kindOf(assignment.getValue(), visiting));
            if (stored.isStranger()) {
                fieldContaminations.putIfAbsent(declaration, assignment);
            }
            kind = kind.worst(stored);
        }
        ReceiverKind added = kindOfFluentArguments(owner, name, true, visiting);
        if (added.isStranger()) {
            fieldContaminations.putIfAbsent(declaration, owner);
        }
        return kind.worst(added);
    }

    /**
     * La procedencia de lo que se guarda en el campo {@code name} de {@code owner}, leyendo el mismo campo de
     * otra instancia de la clase como propio: un constructor de copia ({@code this.catalogo = otro.catalogo},
     * {@code this.medios = new ArrayList<>(otro.medios)}) no contamina el campo.
     */
    private ReceiverKind copying(TypeDeclaration<?> owner, String name, java.util.function.Supplier<ReceiverKind> kind) {
        Optional<Map.Entry<TypeDeclaration<?>, String>> previous = copiedField;
        copiedField = Optional.of(Map.entry(owner, name));
        try {
            return kind.get();
        } finally {
            copiedField = previous;
        }
    }

    private boolean isCopiedField(FieldAccessExpr access) {
        if (copiedField.isEmpty() || !access.getNameAsString().equals(copiedField.get().getValue())) {
            return false;
        }
        ResolvedType scopeType = types.typeOf(access.getScope());
        return scopeType.isReferenceType() && body.resolved(access, () -> copiedField.get().getKey().resolve()
                .getQualifiedName()).equals(scopeType.asReferenceType().getQualifiedName());
    }

    /** La asignación (o el inicializador) que volvió extraño al campo que nombra el receptor, si lo hay. */
    Optional<Node> contaminationOf(Expression receiver) {
        Optional<ResolvedValueDeclaration> value = Optional.empty();
        if (receiver instanceof NameExpr || receiver instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr) {
            value = Optional.of(body.resolved(receiver, () -> receiver instanceof NameExpr name ? name.resolve()
                    : ((FieldAccessExpr) receiver).resolve()));
        }
        return value.filter(ResolvedValueDeclaration::isField)
                .flatMap(field -> body.resolved(receiver, () -> field.asField().toAst()))
                .map(fieldContaminations::get);
    }

    private ReceiverKind kindOfFluentArguments(Node scope, String name, boolean field, Set<Node> visiting) {
        ReceiverKind kind = ReceiverKind.CREATED;
        for (MethodCallExpr call : scope.findAll(MethodCallExpr.class, candidate -> candidate.getScope()
                .filter(receiver -> names(receiver, name, field)).isPresent())) {
            if (types.isFluent(types.typeOf(call.getScope().orElseThrow()))) {
                for (Expression argument : call.getArguments()) {
                    if (!(argument instanceof LambdaExpr) && !(argument instanceof MethodReferenceExpr)) {
                        kind = kind.worst(kindOf(argument, visiting));
                    }
                }
            }
        }
        return kind;
    }

    private ReceiverKind kindOfStoresInto(Node scope, String name, boolean field, Set<Node> visiting) {
        ReceiverKind kind = ReceiverKind.CREATED;
        for (AssignExpr assignment : scope.findAll(AssignExpr.class, candidate -> targets(candidate.getTarget(), name, field))) {
            kind = kind.worst(kindOf(assignment.getValue(), visiting));
        }
        for (MethodCallExpr call : scope.findAll(MethodCallExpr.class, candidate -> candidate.getScope()
                .filter(receiver -> names(receiver, name, field)).isPresent())) {
            if (types.isFluent(types.typeOf(call.getScope().orElseThrow()))) {
                for (Expression argument : call.getArguments()) {
                    if (!(argument instanceof LambdaExpr) && !(argument instanceof MethodReferenceExpr)) {
                        kind = kind.worst(kindOf(argument, visiting));
                    }
                }
            }
        }
        return kind;
    }

    private boolean targets(Expression target, String name, boolean field) {
        if (target instanceof ArrayAccessExpr access) {
            return targets(access.getName(), name, field);
        }
        return names(target, name, field);
    }

    /** Si la expresión nombra la variable (o el campo: un nombre simple que resuelve a un campo, o {@code this.f}). */
    private boolean names(Expression expression, String name, boolean field) {
        if (expression instanceof NameExpr simple) {
            return simple.getNameAsString().equals(name)
                    && (!field || body.resolved(simple, simple::resolve).isField());
        }
        return field && expression instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                && access.getNameAsString().equals(name);
    }

    /** Una variable de patrón vale lo que vale el objeto que se comparó con el patrón. */
    private ReceiverKind kindOfPatternVariable(TypePatternExpr pattern, Set<Node> visiting) {
        Optional<Node> ancestor = pattern.getParentNode();
        while (ancestor.isPresent()) {
            if (ancestor.get() instanceof InstanceOfExpr instanceOf) {
                return kindOf(instanceOf.getExpression(), visiting);
            }
            if (ancestor.get() instanceof SwitchExpr switchExpr) {
                return kindOf(switchExpr.getSelector(), visiting);
            }
            if (ancestor.get() instanceof SwitchStmt switchStmt) {
                return kindOf(switchStmt.getSelector(), visiting);
            }
            ancestor = ancestor.get().getParentNode();
        }
        return ReceiverKind.PARAMETER;
    }

    @Override
    public String toString() {
        return body.toString();
    }
}
