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
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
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
 * <li>un campo propio vale lo peor de todo lo que se le asigna en el tipo (E-053), salvo la transición del patrón
 *     State: lo que devuelve un mensaje al mismo campo, del mismo tipo, sin argumentos del tipo del campo
 *     ({@code estado = estado.siguiente()}, D-096, D-102);</li>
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
    private final Provenance provenance = new Provenance();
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
        if (scope instanceof ThisExpr) {
            return kindOfOwnReferenceReturns(reference, visiting);
        }
        if (scope instanceof SuperExpr) {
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
            if (!allStatic && methods.stream().noneMatch(ResolvedMethodDeclaration::isStatic)
                    && types.isFluent(body.resolved(scope, () -> ((TypeExpr) scope).getType().resolve()))) {
                // Map.Entry::getKey: el elemento de un tipo que se encadena vale lo que vale el stream que lo recorre
                return ReceiverKind.CREATED;
            }
            return allStatic && methods.stream().noneMatch(this::receivesDomainObject) ? ReceiverKind.CREATED
                    : ReceiverKind.STRANGER;
        }
        return types.isFluent(types.typeOf(scope)) ? kindOf(scope, visiting) : ReceiverKind.STRANGER;
    }

    private ReceiverKind kindOf(Expression expression, Set<Node> visiting) {
        return expression.accept(provenance, visiting);
    }

    /**
     * La procedencia de cada forma de expresión (§5.3: un visitor en lugar de una cadena de {@code instanceof}).
     * Lo que no es una de estas formas (literales, operaciones, lambdas) es un objeto creado.
     */
    private final class Provenance extends GenericVisitorWithDefaults<ReceiverKind, Set<Node>> {

        @Override
        public ReceiverKind defaultAction(Node node, Set<Node> visiting) {
            return ReceiverKind.CREATED;
        }

        @Override
        public ReceiverKind visit(ThisExpr expression, Set<Node> visiting) {
            return ReceiverKind.SELF;
        }

        @Override
        public ReceiverKind visit(SuperExpr expression, Set<Node> visiting) {
            return ReceiverKind.SELF;
        }

        @Override
        public ReceiverKind visit(EnclosedExpr enclosed, Set<Node> visiting) {
            return kindOf(enclosed.getInner(), visiting);
        }

        @Override
        public ReceiverKind visit(CastExpr cast, Set<Node> visiting) {
            return kindOf(cast.getExpression(), visiting);
        }

        @Override
        public ReceiverKind visit(AssignExpr assignment, Set<Node> visiting) {
            return kindOf(assignment.getValue(), visiting);
        }

        @Override
        public ReceiverKind visit(ArrayAccessExpr access, Set<Node> visiting) {
            return kindOf(access.getName(), visiting);
        }

        @Override
        public ReceiverKind visit(ConditionalExpr conditional, Set<Node> visiting) {
            return kindOf(conditional.getThenExpr(), visiting).worst(kindOf(conditional.getElseExpr(), visiting));
        }

        @Override
        public ReceiverKind visit(SwitchExpr switchExpr, Set<Node> visiting) {
            return kindOfSwitch(switchExpr, visiting);
        }

        @Override
        public ReceiverKind visit(ArrayCreationExpr creation, Set<Node> visiting) {
            return creation.getInitializer().map(values -> kindOf(values, visiting)).orElse(ReceiverKind.CREATED);
        }

        @Override
        public ReceiverKind visit(ArrayInitializerExpr values, Set<Node> visiting) {
            return worstOf(values.getValues(), visiting);
        }

        @Override
        public ReceiverKind visit(ObjectCreationExpr creation, Set<Node> visiting) {
            return kindOfCreation(creation, visiting);
        }

        @Override
        public ReceiverKind visit(NameExpr name, Set<Node> visiting) {
            return kindOfName(name, visiting);
        }

        @Override
        public ReceiverKind visit(FieldAccessExpr access, Set<Node> visiting) {
            return kindOfFieldAccess(access, visiting);
        }

        @Override
        public ReceiverKind visit(MethodCallExpr call, Set<Node> visiting) {
            return kindOfResult(call, visiting);
        }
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
            return kindOfOwnReturns(call, visiting);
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
     * El resultado de un mensaje a sí mismo vale lo peor de lo que devuelve el método propio (E-069, D-064):
     * un método propio que devuelve un extraño ({@code yo(carrito.catalogo())}, {@code catalogoDe(carrito)})
     * no lo blanquea. Un método heredado del JDK, sin cuerpo o ya en recorrido es un resultado propio.
     */
    private ReceiverKind kindOfOwnReturns(MethodCallExpr call, Set<Node> visiting) {
        Optional<MethodDeclaration> own = ownMethodCalledBy(call);
        if (own.isEmpty() || own.get().getBody().isEmpty() || !visiting.add(own.get())) {
            return ReceiverKind.SELF_RESULT;
        }
        ReceiverKind kind = ReceiverKind.SELF_RESULT;
        for (ReturnStmt returned : own.get().getBody().get().findAll(ReturnStmt.class)) {
            if (returned.findAncestor(LambdaExpr.class).isEmpty() && returned.getExpression().isPresent()) {
                kind = kind.worst(kindOf(returned.getExpression().get(), visiting));
            }
        }
        return kind;
    }

    /**
     * {@code this::metodo} vale lo peor de lo que devuelven los métodos propios con ese nombre (E-069
     * reabierta: {@code Optional.of(carrito).map(this::suCatalogo)} no blanquea al extraño). Sin cuerpo
     * propio, es un resultado propio.
     */
    private ReceiverKind kindOfOwnReferenceReturns(MethodReferenceExpr reference, Set<Node> visiting) {
        Optional<TypeDeclaration> owner = reference.findAncestor(TypeDeclaration.class);
        ReceiverKind kind = ReceiverKind.SELF_RESULT;
        if (owner.isEmpty()) {
            return kind;
        }
        for (MethodDeclaration own : ((TypeDeclaration<?>) owner.get()).getMethodsByName(reference.getIdentifier())) {
            if (own.getBody().isEmpty() || !visiting.add(own)) {
                continue;
            }
            for (ReturnStmt returned : own.getBody().get().findAll(ReturnStmt.class)) {
                if (returned.findAncestor(LambdaExpr.class).isEmpty() && returned.getExpression().isPresent()) {
                    kind = kind.worst(kindOf(returned.getExpression().get(), visiting));
                }
            }
        }
        return kind;
    }

    /**
     * El método propio que invoca una llamada sin receptor o a {@code this}: el único del tipo que la contiene
     * con ese nombre y esa aridad; si hay sobrecargas, el que resuelve el solver (falla cerrado). Un método
     * heredado no tiene código propio.
     */
    private Optional<MethodDeclaration> ownMethodCalledBy(MethodCallExpr call) {
        Optional<TypeDeclaration> owner = call.findAncestor(TypeDeclaration.class);
        if (owner.isEmpty()) {
            return Optional.empty();
        }
        List<MethodDeclaration> candidates = ((TypeDeclaration<?>) owner.get()).getMethodsByName(call.getNameAsString()).stream()
                .filter(method -> method.getParameters().size() == call.getArguments().size()).toList();
        if (candidates.size() <= 1) {
            return candidates.stream().findFirst();
        }
        return body.resolved(call, () -> call.resolve().toAst()).filter(MethodDeclaration.class::isInstance)
                .map(MethodDeclaration.class::cast);
    }

    /**
     * Lo peor que recibe un parámetro de un método en las llamadas propias a ese método dentro de su tipo
     * (sin receptor o a {@code this}): pasarle un extraño a un método propio no lo vuelve amigo (E-049, D-064).
     */
    private ReceiverKind kindOfArgumentsAtOwnCalls(MethodDeclaration method, int position, Set<Node> visiting) {
        Optional<TypeDeclaration> owner = method.findAncestor(TypeDeclaration.class);
        if (owner.isEmpty()) {
            return ReceiverKind.PARAMETER;
        }
        ReceiverKind kind = ReceiverKind.PARAMETER;
        String name = method.getNameAsString();
        int arity = method.getParameters().size();
        List<MethodCallExpr> calls = owner.get().findAll(MethodCallExpr.class, candidate -> candidate.getNameAsString()
                .equals(name) && candidate.getArguments().size() == arity
                && candidate.getScope().map(scope -> scope instanceof ThisExpr).orElse(true));
        for (MethodCallExpr call : calls) {
            if (ownMethodCalledBy(call).filter(called -> called == method).isPresent()) {
                Expression argument = call.getArgument(position);
                if (!(argument instanceof LambdaExpr) && !(argument instanceof MethodReferenceExpr)) {
                    kind = kind.worst(kindOf(argument, visiting));
                }
            }
        }
        return kind;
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

    /**
     * Un parámetro de {@code catch} es un amigo; el de un método, un amigo salvo que una llamada propia le
     * pase un extraño (E-049); el de una lambda vale lo que vale la colección que recorre o, si la lambda va
     * a un método propio, lo peor de los demás argumentos de esa llamada (E-069).
     */
    private ReceiverKind kindOfParameter(Parameter parameter, Set<Node> visiting) {
        if (parameter.getParentNode().filter(CatchClause.class::isInstance).isPresent()) {
            return ReceiverKind.PARAMETER;
        }
        Optional<MethodDeclaration> method = parameter.getParentNode().filter(MethodDeclaration.class::isInstance)
                .map(MethodDeclaration.class::cast);
        if (method.isPresent()) {
            return kindOfArgumentsAtOwnCalls(method.get(), method.get().getParameters().indexOf(parameter), visiting);
        }
        Optional<LambdaExpr> lambda = parameter.getParentNode().filter(LambdaExpr.class::isInstance).map(LambdaExpr.class::cast);
        if (lambda.isEmpty()) {
            return ReceiverKind.PARAMETER;
        }
        Optional<MethodCallExpr> ownCall = lambda.get().getParentNode().filter(MethodCallExpr.class::isInstance)
                .map(MethodCallExpr.class::cast)
                .filter(call -> call.getScope().map(scope -> scope instanceof ThisExpr).orElse(true));
        if (ownCall.isPresent()) {
            ReceiverKind kind = ReceiverKind.PARAMETER;
            for (Expression argument : ownCall.get().getArguments()) {
                if (argument != lambda.get() && !(argument instanceof LambdaExpr) && !(argument instanceof MethodReferenceExpr)) {
                    kind = kind.worst(kindOf(argument, visiting));
                }
            }
            return kind;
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
            if (isTransition(assignment, declaration, name, visiting)) {
                continue;
            }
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
     * La transición del patrón State (Fase 9a, D-096): {@code estado = estado.siguiente()}. El campo se reemplaza por lo
     * que devuelve un mensaje a ese mismo campo, del mismo tipo que el campo. El estado nuevo es el colaborador propio
     * que el anterior eligió como sucesor, no un objeto ajeno que se guarda (E-053): no contamina el campo. También es
     * transición un ternario cuyas dos ramas lo son (o dejan el campo como está) y una local que se inicializa con una
     * transición y no se vuelve a asignar.
     *
     * <p>No es transición (contamina como cualquier otra asignación, D-102): un argumento extraño
     * ({@code estado.con(carrito.catalogo())}), un resultado de otro tipo, o un argumento del tipo del campo o asignable
     * a él ({@code estado.luego(nuevo)}, E-109): el mensaje lo puede devolver tal cual, y eso es un setter lavado.
     */
    private boolean isTransition(AssignExpr assignment, Node declaration, String name, Set<Node> visiting) {
        if (assignment.getOperator() != AssignExpr.Operator.ASSIGN || !(declaration instanceof FieldDeclaration field)) {
            return false;
        }
        Optional<VariableDeclarator> variable = field.getVariables().stream()
                .filter(candidate -> candidate.getNameAsString().equals(name)).findFirst();
        if (variable.isEmpty()) {
            return false;
        }
        ResolvedType fieldType = body.resolved(variable.get(), () -> variable.get().getType().resolve());
        return transitionValue(assignment.getValue(), fieldType, name, visiting, new HashSet<>());
    }

    private boolean transitionValue(Expression expression, ResolvedType fieldType, String name, Set<Node> visiting,
            Set<Node> locals) {
        Expression value = expression;
        while (value instanceof EnclosedExpr enclosed) {
            value = enclosed.getInner();
        }
        if (names(value, name, true)) {
            return true;
        }
        if (value instanceof ConditionalExpr conditional) {
            return transitionValue(conditional.getThenExpr(), fieldType, name, visiting, locals)
                    && transitionValue(conditional.getElseExpr(), fieldType, name, visiting, locals);
        }
        if (value instanceof NameExpr local) {
            return transitionLocal(local, fieldType, name, visiting, locals);
        }
        if (!(value instanceof MethodCallExpr call) || call.getScope().filter(scope -> names(scope, name, true)).isEmpty()) {
            return false;
        }
        String returned = body.resolved(call, () -> call.resolve().getReturnType().describe());
        return fieldType.describe().equals(returned) && call.getArguments().stream()
                .noneMatch(argument -> kindOf(argument, visiting).isStranger()
                        || body.resolved(argument, () -> fieldType.isAssignableBy(types.typeOf(argument))));
    }

    /** Una local del mismo miembro, única con ese nombre, inicializada con una transición y nunca reasignada. */
    private boolean transitionLocal(NameExpr local, ResolvedType fieldType, String name, Set<Node> visiting,
            Set<Node> locals) {
        Optional<Node> scope = local.findAncestor(Node.class,
                candidate -> candidate instanceof BodyDeclaration || candidate instanceof LambdaExpr);
        if (scope.isEmpty()) {
            return false;
        }
        String localName = local.getNameAsString();
        List<VariableDeclarator> declared = scope.get().findAll(VariableDeclarator.class,
                candidate -> candidate.getNameAsString().equals(localName)
                        && candidate.getParentNode().filter(VariableDeclarationExpr.class::isInstance).isPresent());
        boolean reassigned = !scope.get().findAll(AssignExpr.class,
                candidate -> candidate.getTarget() instanceof NameExpr target
                        && target.getNameAsString().equals(localName)).isEmpty();
        if (declared.size() != 1 || reassigned || declared.getFirst().getInitializer().isEmpty()
                || !locals.add(declared.getFirst())) {
            return false;
        }
        return transitionValue(declared.getFirst().getInitializer().get(), fieldType, name, visiting, locals);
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
