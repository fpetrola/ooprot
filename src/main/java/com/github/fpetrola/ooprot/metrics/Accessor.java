package com.github.fpetrola.ooprot.metrics;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.EmptyStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * Decide por la procedencia, no por el nombre ni por la forma, si un método es un accesor de atributos de
 * su clase (D-036, ampliado en la Fase 4 por D-058 y D-069, E-026 a E-032, E-072 a E-074):
 * <ul>
 * <li><b>getter</b>: de instancia, no {@code void}; todo lo que devuelve sale del estado propio (o es un
 *     relleno neutro), siguiendo alias locales, contenedores, vistas, envoltorios e identidades
 *     ({@link FieldProvenance}); las otras sentencias no importan;</li>
 * <li><b>setter</b>: de instancia, con parámetros; a un campo le llega un parámetro sin transformar (por
 *     procedencia: alias, envoltorios, identidades, ramas iguales, lambdas, {@code forEach}) o el mismo campo de otra
 *     instancia del propio tipo, y el resto del cuerpo es relleno o una guarda de null sobre un parámetro, con a lo
 *     sumo un {@code return this;} final (setter fluido; E-099, E-102, D-093).</li>
 * </ul>
 * El campo es de instancia (o componente de record) de la clase que declara el método o de uno de sus
 * ancestros. Una asignación compuesta ({@code saldo += monto}) cambia el estado con lo que había: es
 * comportamiento, no un setter. Un getter delegado ({@code return detalle.total();}) tampoco es accesor:
 * es "ocultar al delegado" (E-033, aceptada en D-058). {@code darTotal()} que devuelve un campo es un
 * getter aunque no se llame {@code get...}.
 */
public final class Accessor {

    private final MethodDeclaration method;
    private final Optional<TypeDeclaration<?>> owner;

    public Accessor(MethodDeclaration method) {
        this.method = method;
        this.owner = method.findAncestor(TypeDeclaration.class).map(type -> (TypeDeclaration<?>) type);
    }

    /** El método como si estuviera declarado en {@code owner} (para juzgar un método antes de agregarlo). */
    public Accessor(MethodDeclaration method, TypeDeclaration<?> owner) {
        this.method = method;
        this.owner = Optional.of(owner);
    }

    /** Los atributos a los que accede (uno un getter; los asignados un setter), o vacío si no es accesor. */
    Set<String> attributes() {
        return found().map(Found::fields).orElse(Set.of());
    }

    public boolean isAccessor() {
        return !attributes().isEmpty();
    }

    /** Qué clase de accesor es y de qué campos, para la evidencia ({@code getter de total}); vacío si no lo es. */
    public Optional<String> describe() {
        return found().map(accessor -> accessor.kind() + " de " + String.join(", ", accessor.fields()));
    }

    /**
     * El parámetro al que el método le entrega un campo entero tal cual (E-075, E-114, P-29): una función o un portador
     * del JDK que le pasó quien llama ({@code uso.apply(catalogo)}, {@code destino.addAll(items)}); vacío si no.
     */
    public Optional<String> handsOverTo() {
        return found().flatMap(Found::receiver);
    }

    /**
     * Los campos a los que les llega un parámetro sin transformar (por procedencia, o con un {@code new} del tipo del
     * campo), aunque el resto del cuerpo haga otra cosa: un efecto o una guarda real (E-100). Si el método es un setter,
     * son sus campos; si no, son la pista de {@code DISGUISED_ACCESSOR/SETTER_WITH_EFFECT}.
     */
    public Set<String> fieldsTakingAParameter() {
        if (method.isStatic() || method.getParameters().isEmpty() || method.getBody().isEmpty()) {
            return Set.of();
        }
        Set<String> fields = instanceFields();
        Set<String> taking = new LinkedHashSet<>();
        for (AssignExpr assignment : method.getBody().get().findAll(AssignExpr.class,
                candidate -> candidate.getOperator() == AssignExpr.Operator.ASSIGN)) {
            fieldTarget(assignment).filter(fields::contains)
                    .filter(field -> FieldProvenance.carriesParameter(method, owner, assignment.getValue())
                            || constructsFromParameters(assignment.getValue(), field))
                    .ifPresent(taking::add);
        }
        return taking;
    }

    /** Qué accesor es: el getter, el setter o la entrega a un parámetro, en ese orden. */
    private Optional<Found> found() {
        if (method.isStatic() || method.getBody().isEmpty() || method.getBody().get().getStatements().isEmpty()) {
            return Optional.empty();
        }
        NodeList<Statement> statements = method.getBody().get().getStatements();
        Set<String> fields = instanceFields();
        Set<String> returned = method.getType().isVoidType() ? Set.of() : returned(statements, fields);
        if (!returned.isEmpty()) {
            return Optional.of(new Found("getter", returned, Optional.empty()));
        }
        Set<String> assigned = assigned(statements, fields);
        if (!assigned.isEmpty()) {
            return Optional.of(new Found("setter", assigned, Optional.empty()));
        }
        Map<String, Set<String>> handed = new FieldProvenance(method, fields, owner).handedOver(jdkParameters());
        return handed.entrySet().stream().findFirst()
                .map(entry -> new Found("getter por argumento", entry.getValue(), Optional.of(entry.getKey())));
    }

    /** Un accesor encontrado: su clase, sus campos y, si entrega el campo, a qué parámetro. */
    private record Found(String kind, Set<String> fields, Optional<String> receiver) {
    }

    /** Interfaces funcionales del JDK que reciben un valor (un {@code Supplier} o un {@code Runnable} no reciben nada). */
    private static final Set<String> FUNCTIONAL = Set.of("Function", "BiFunction", "Consumer", "BiConsumer", "Predicate",
            "BiPredicate", "UnaryOperator", "BinaryOperator", "ToIntFunction", "ToLongFunction", "ToDoubleFunction",
            "ToIntBiFunction", "ToLongBiFunction", "ToDoubleBiFunction", "ObjIntConsumer", "ObjLongConsumer",
            "ObjDoubleConsumer", "IntFunction", "LongFunction", "DoubleFunction", "IntConsumer", "LongConsumer",
            "DoubleConsumer", "IntPredicate", "LongPredicate", "DoublePredicate", "IntUnaryOperator", "LongUnaryOperator",
            "DoubleUnaryOperator", "IntBinaryOperator", "LongBinaryOperator", "DoubleBinaryOperator");
    /** Portadores del JDK: colecciones, mapas y acumuladores de texto que el que llama recibe de vuelta llenos. */
    private static final Set<String> CARRIERS = Set.of("Collection", "List", "Set", "Map", "Queue", "Deque",
            "SequencedCollection", "SequencedSet", "SequencedMap", "SortedSet", "SortedMap", "NavigableSet", "NavigableMap",
            "ArrayList", "LinkedList", "HashSet", "LinkedHashSet", "TreeSet", "HashMap", "LinkedHashMap", "TreeMap",
            "ArrayDeque", "Vector", "Stack", "Hashtable", "Properties", "EnumMap", "StringBuilder", "StringBuffer",
            "Appendable");

    /**
     * Los parámetros cuyo tipo escrito es una interfaz funcional o un portador del JDK (por nombre, con o sin paquete):
     * el valor si es portador ({@code true}) o función ({@code false}).
     */
    private Map<String, Boolean> jdkParameters() {
        Map<String, Boolean> parameters = new LinkedHashMap<>();
        for (Parameter parameter : method.getParameters()) {
            if (!parameter.getType().isClassOrInterfaceType()) {
                continue;
            }
            var written = parameter.getType().asClassOrInterfaceType();
            String simple = written.getNameAsString();
            boolean jdk = written.getScope().map(scope -> scope.asString().startsWith("java.")).orElse(true);
            if (jdk && CARRIERS.contains(simple)) {
                parameters.put(parameter.getNameAsString(), true);
            } else if (jdk && FUNCTIONAL.contains(simple)) {
                parameters.put(parameter.getNameAsString(), false);
            }
        }
        return parameters;
    }

    /**
     * Si es un getter que devuelve la colección propia entera en otro orden ({@code sorted}, {@code reversed}): para que
     * el rechazo diga que ordenar no descarta elementos, en lugar de "no hace nada con él" (D-088).
     */
    public boolean exposesReorderedState() {
        return isAccessor() && !method.getType().isVoidType()
                && new FieldProvenance(method, instanceFields(), owner).returnsReorderedState();
    }

    /** Los campos de los que sale lo que devuelve, por procedencia y no por forma (D-069). */
    private Set<String> returned(NodeList<Statement> statements, Set<String> fields) {
        FieldProvenance provenance = new FieldProvenance(method, fields, owner);
        Set<String> returned = new LinkedHashSet<>(provenance.returnedFields());
        returned.removeAll(provenance.recomputedFields(this::constructsFromParameters));
        return returned;
    }

    private static Optional<Expression> returnedValue(Statement statement) {
        return statement.toReturnStmt().flatMap(ReturnStmt::getExpression);
    }

    /**
     * Los campos de un setter (E-099, D-093): a un campo propio le llega un parámetro sin transformar (por procedencia,
     * {@link FieldProvenance#carriesParameter}) o el mismo campo de otra instancia del propio tipo (E-102), y el resto
     * del cuerpo es relleno ({@code items.size();}, alias locales, la lambda que hace la asignación y su
     * {@code run()}/{@code forEach}) o una guarda de null sobre un parámetro ({@code if (e != null) {...}},
     * {@code if (e == null) return;}, {@code Objects.requireNonNull(e);}). Un efecto o una guarda real
     * ({@code items.add(e)}, {@code if (items.contains(e)) throw ...}) lo vuelve comportamiento (E-100, Fase 8).
     */
    private Set<String> assigned(NodeList<Statement> statements, Set<String> fields) {
        if (method.getParameters().isEmpty() || method.getBody().isEmpty()) {
            return Set.of();
        }
        List<Statement> body = statements;
        if (endsReturningThis(statements)) {
            body = statements.subList(0, statements.size() - 1);
        } else if (!method.getType().isVoidType()) {
            return Set.of();
        }
        Set<AssignExpr> setting = new HashSet<>();
        Set<String> attributes = new LinkedHashSet<>();
        for (AssignExpr assignment : method.getBody().get().findAll(AssignExpr.class,
                candidate -> candidate.getOperator() == AssignExpr.Operator.ASSIGN)) {
            Optional<String> field = fieldTarget(assignment).filter(fields::contains);
            if (field.isPresent() && (FieldProvenance.carriesParameter(method, owner, assignment.getValue())
                    || copiesAnotherInstance(assignment.getValue(), field.get(), fields)
                    || constructsFromParameters(assignment.getValue(), field.get()))) {
                setting.add(assignment);
                attributes.add(field.get());
            }
        }
        if (attributes.isEmpty() || !body.stream().allMatch(statement -> isFillerAround(statement, setting))) {
            return Set.of();
        }
        return attributes;
    }

    /**
     * {@code f = new T(p, ...)} con {@code T} el tipo declarado del campo y cada argumento un parámetro tal cual (o un
     * literal): el setter del dato de adentro, con un {@code new} en el medio (E-101, D-126). Construir otro tipo (un
     * estado nuevo que cumple el rol del campo: {@code estado = new Entregado(firma)}) o con un cálculo es comportamiento.
     */
    private boolean constructsFromParameters(Expression value, String field) {
        Expression current = value;
        while (current instanceof com.github.javaparser.ast.expr.EnclosedExpr enclosed) {
            current = enclosed.getInner();
        }
        if (!(current instanceof com.github.javaparser.ast.expr.ObjectCreationExpr creation)
                || creation.getAnonymousClassBody().isPresent() || creation.getArguments().isEmpty()) {
            return false;
        }
        Optional<String> declared = owner.flatMap(type -> type.getFieldByName(field))
                .map(found -> found.getVariable(0).getType())
                .map(written -> written.isClassOrInterfaceType() ? written.asClassOrInterfaceType().getNameAsString()
                        : written.asString());
        if (declared.isEmpty() || !declared.get().equals(creation.getType().getNameAsString())) {
            return false;
        }
        boolean someParameter = false;
        for (Expression argument : creation.getArguments()) {
            if (argument instanceof NameExpr name && isParameter(name.getNameAsString())) {
                someParameter = true;
            } else if (!argument.isLiteralExpr()) {
                return false;
            }
        }
        return someParameter;
    }

    /** {@code f = otro.f} con {@code otro} un parámetro del propio tipo (E-102). */
    private boolean copiesAnotherInstance(Expression value, String field, Set<String> fields) {
        boolean mentionsOwnTypeParameter = value.findAll(NameExpr.class).stream().anyMatch(name -> method.getParameters()
                .stream().anyMatch(parameter -> parameter.getNameAsString().equals(name.getNameAsString())
                        && owner.filter(type -> parameter.getType().asString().equals(type.getNameAsString())).isPresent()));
        return mentionsOwnTypeParameter && new FieldProvenance(method, fields, owner).fieldsCarriedBy(value).contains(field);
    }

    private static final Set<String> FILLER_CALLS = Set.of("size", "isEmpty", "contains", "containsKey", "containsValue",
            "get", "hashCode", "toString", "equals", "length", "isPresent", "count");
    private static final Set<String> LAMBDA_CALLS = Set.of("run", "accept", "apply", "get", "call", "test");

    /** Si la sentencia es una de las asignaciones del setter, relleno o una guarda de null sobre un parámetro. */
    private boolean isFillerAround(Statement statement, Set<AssignExpr> setting) {
        return switch (statement) {
            case EmptyStmt ignored -> true;
            case BlockStmt block -> block.getStatements().stream().allMatch(inner -> isFillerAround(inner, setting));
            case ExpressionStmt expression -> isFillerExpression(expression.getExpression(), setting);
            case IfStmt guard -> isNullGuard(guard, setting);
            default -> false;
        };
    }

    private boolean isFillerExpression(Expression expression, Set<AssignExpr> setting) {
        return switch (expression) {
            case AssignExpr assignment -> setting.contains(assignment) || isLocal(assignment.getTarget());
            case VariableDeclarationExpr declaration -> declaration.getVariables().stream()
                    .allMatch(variable -> variable.getInitializer().map(initial -> isFillerValue(initial, setting)).orElse(true));
            case MethodCallExpr call -> isFillerCall(call, setting);
            default -> false;
        };
    }

    /** Un valor sin efectos: no llama a nada salvo consultas o envoltorios; una lambda que solo hace el setter. */
    private boolean isFillerValue(Expression value, Set<AssignExpr> setting) {
        if (value instanceof LambdaExpr lambda) {
            return onlySets(lambda, setting);
        }
        return value.findAll(MethodCallExpr.class).stream().allMatch(call -> FILLER_CALLS.contains(call.getNameAsString())
                || Set.of("of", "ofNullable", "requireNonNull", "orElseThrow", "copyOf", "valueOf").contains(call.getNameAsString()));
    }

    private boolean isFillerCall(MethodCallExpr call, Set<AssignExpr> setting) {
        if (call.getNameAsString().equals("forEach") && call.getArguments().size() == 1
                && call.getArgument(0) instanceof LambdaExpr lambda) {
            return onlySets(lambda, setting);
        }
        if (call.getNameAsString().equals("requireNonNull") && call.getArguments().size() >= 1
                && call.getArgument(0) instanceof NameExpr name && isParameter(name.getNameAsString())) {
            return true;
        }
        if (LAMBDA_CALLS.contains(call.getNameAsString()) && call.getScope().filter(NameExpr.class::isInstance).isPresent()) {
            String local = call.getScope().get().asNameExpr().getNameAsString();
            Optional<VariableDeclarator> declared = method.findAll(VariableDeclarator.class,
                    variable -> variable.getNameAsString().equals(local)).stream().findFirst();
            if (declared.flatMap(VariableDeclarator::getInitializer).filter(LambdaExpr.class::isInstance).isPresent()) {
                return onlySets((LambdaExpr) declared.get().getInitializer().get(), setting);
            }
        }
        return FILLER_CALLS.contains(call.getNameAsString()) && call.getArguments().stream()
                .allMatch(argument -> argument.findAll(MethodCallExpr.class).isEmpty());
    }

    private boolean onlySets(LambdaExpr lambda, Set<AssignExpr> setting) {
        Statement body = lambda.getBody();
        return body instanceof ExpressionStmt expression && expression.getExpression() instanceof AssignExpr assignment
                ? setting.contains(assignment) : isFillerAround(body, setting) && !body.findAll(AssignExpr.class).isEmpty();
    }

    /** {@code if (p != null) { setter }} sin else, o {@code if (p == null) return;/throw ...;} (p un parámetro). */
    private boolean isNullGuard(IfStmt guard, Set<AssignExpr> setting) {
        if (!(guard.getCondition() instanceof BinaryExpr comparison) || guard.getElseStmt().isPresent()) {
            return false;
        }
        boolean onParameter = isParameterName(comparison.getLeft()) && comparison.getRight().isNullLiteralExpr()
                || isParameterName(comparison.getRight()) && comparison.getLeft().isNullLiteralExpr();
        if (!onParameter) {
            return false;
        }
        if (comparison.getOperator() == BinaryExpr.Operator.NOT_EQUALS) {
            return isFillerAround(guard.getThenStmt(), setting);
        }
        Statement then = guard.getThenStmt() instanceof BlockStmt block && block.getStatements().size() == 1
                ? block.getStatement(0) : guard.getThenStmt();
        return comparison.getOperator() == BinaryExpr.Operator.EQUALS
                && (then instanceof ThrowStmt || then instanceof ReturnStmt returned && returned.getExpression().isEmpty());
    }

    private boolean isParameterName(Expression expression) {
        return expression instanceof NameExpr name && isParameter(name.getNameAsString());
    }

    private boolean isLocal(Expression target) {
        return target instanceof NameExpr name && !method.findAll(VariableDeclarator.class,
                variable -> variable.getNameAsString().equals(name.getNameAsString())).isEmpty();
    }

    private static boolean endsReturningThis(NodeList<Statement> statements) {
        return statements.size() > 1 && returnedValue(statements.get(statements.size() - 1))
                .filter(Expression::isThisExpr).isPresent();
    }

    /** {@code f = p} (con {@code f} distinto de {@code p}) o {@code this.f = p}. */
    private Optional<String> fieldTarget(AssignExpr assignment) {
        Expression target = assignment.getTarget();
        if (target.isFieldAccessExpr() && target.asFieldAccessExpr().getScope() instanceof ThisExpr) {
            return Optional.of(target.asFieldAccessExpr().getNameAsString());
        }
        return target.toNameExpr().filter(name -> !isLocal(name)).map(NameExpr::getNameAsString)
                .filter(name -> !isParameter(name) && !isLambdaParameter(target, name));
    }

    private static boolean isLambdaParameter(Expression target, String name) {
        return target.findAncestor(LambdaExpr.class).stream().flatMap(lambda -> lambda.getParameters().stream())
                .anyMatch(parameter -> parameter.getNameAsString().equals(name));
    }

    private boolean isParameter(String name) {
        return method.getParameters().stream().map(Parameter::getNameAsString).anyMatch(name::equals);
    }

    /** Los campos de instancia de la clase dueña y de sus ancestros (E-032); los componentes de un record. */
    private Set<String> instanceFields() {
        Set<String> fields = new HashSet<>();
        owner.ifPresent(type -> {
            type.getFields().stream().filter(field -> !field.isStatic())
                    .forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getNameAsString())));
            if (type instanceof RecordDeclaration record) {
                record.getParameters().forEach(component -> fields.add(component.getNameAsString()));
            }
            if (type instanceof ClassOrInterfaceDeclaration declaration && !declaration.getExtendedTypes().isEmpty()) {
                new MeasuredClass(type).addInheritedInstanceFieldsTo(fields);
            }
        });
        return fields;
    }
}
