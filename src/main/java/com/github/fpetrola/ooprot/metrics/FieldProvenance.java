package com.github.fpetrola.ooprot.metrics;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.ArrayAccessExpr;
import com.github.javaparser.ast.expr.ArrayCreationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ForEachStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.stmt.YieldStmt;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;

/**
 * La procedencia de lo que devuelve un método respecto del estado de su objeto (D-069, D-076, D-077, E-072 a E-074,
 * E-082 a E-084): sigue los alias locales (también reasignados o declarados sin valor), los arreglos y
 * contenedores armados con el campo, el {@code for} que lo recorre sin elegir, las lambdas locales que lo
 * devuelven, las ramas de un ternario o un {@code switch}, y los envoltorios e identidades que no cambian el
 * dato: {@code Optional.of(f).get()}, {@code List.of(f).get(0)}, {@code Objects.requireNonNull(Else)}, copias y
 * vistas de colecciones ({@code entrySet}, {@code keySet}, {@code values}, {@code stream().toList()},
 * {@code collect(toMap(...))}), {@code f + 0}, {@code -(-f)}, {@code Math.max(f, f)}, {@code Integer.valueOf(f)},
 * {@code String.valueOf(f)}, {@code f.add(ZERO)}, {@code f.negate().negate()}, {@code f.toString()},
 * {@code f.trim()}, {@code f.doubleValue()}, {@code f.setScale(n)}.
 *
 * <p>Desde D-076 también: la alternativa de un chequeo de null sobre el mismo campo es relleno
 * ({@code f != null ? f : new X()}, {@code Optional.ofNullable(f).orElse(...)}, {@code requireNonNullElse(f, ...)},
 * {@code if (f == null) return new X(); return f;}); un campo leído a través de cualquier expresión del propio tipo
 * es estado propio ({@code yo.f} con {@code yo = this}, {@code otro.f} con {@code otro} del propio tipo,
 * {@code new Propio(...).f}); una lambda identidad o constante no cambia el dato ({@code map(c -> c)},
 * {@code filter(c -> true)}, {@code Function<X, X> f = c -> c; f.apply(campo)}); y un método propio vale lo que
 * devuelve con los argumentos de la llamada ({@code mismo(campo)} con {@code mismo(x) { return x; }}).
 *
 * <p>Las otras sentencias no importan. Un valor calculado con el campo y otra cosa ({@code monto.multiply(cantidad)},
 * {@code precios.get(libro)}, {@code unidades - otra}) no sale del estado propio: es comportamiento. Un elemento
 * de una colección propia ({@code ventas.getLast()}, {@code ventas.get(posicion)}) no es el estado entero (D-077);
 * uno elegido por un índice o una clave fija ({@code importes.get(0)}, {@code partes[1]}) sí: es la colección usada
 * como registro posicional (E-087). Un elemento elegido por una
 * condición dentro de un {@code for} es una búsqueda, no un getter.
 */
final class FieldProvenance {

    /** Estáticas que meten sus argumentos en un contenedor: sacar un elemento devuelve el argumento. */
    private static final Set<String> CONTAINING_STATICS = Set.of("Optional.of", "Optional.ofNullable", "List.of", "Set.of",
            "Stream.of", "Arrays.asList", "Map.of", "Map.entry", "Collections.singletonList", "Collections.singleton",
            "Collections.singletonMap");
    /** Estáticas que devuelven el primer argumento salvo que sea null (E-082). */
    private static final Set<String> NULL_DEFAULT_STATICS = Set.of("Objects.requireNonNullElse",
            "Objects.requireNonNullElseGet");
    /** Estáticas que devuelven su argumento tal cual, convertido o como vista inmodificable. */
    private static final Set<String> WRAPPING_STATICS = Set.of("List.copyOf", "Set.copyOf", "Map.copyOf",
            "Objects.requireNonNull", "Objects.toString", "String.valueOf",
            "Integer.valueOf", "Long.valueOf", "Double.valueOf", "Float.valueOf", "Short.valueOf", "Byte.valueOf",
            "Boolean.valueOf", "Character.valueOf", "BigDecimal.valueOf", "BigInteger.valueOf",
            "Collections.unmodifiableList", "Collections.unmodifiableSet", "Collections.unmodifiableMap",
            "Collections.unmodifiableCollection", "Collections.unmodifiableSortedSet", "Collections.unmodifiableSortedMap",
            "Collections.unmodifiableNavigableSet", "Collections.unmodifiableNavigableMap",
            "Collections.unmodifiableSequencedCollection");
    /** Estáticas que solo son identidad si todos sus argumentos salen del estado propio ({@code Math.max(f, f)}). */
    private static final Set<String> IDEMPOTENT_STATICS = Set.of("Math.max", "Math.min");
    /** Mensajes al dato que lo devuelven tal cual, convertido o como vista (con argumentos literales a lo sumo). */
    private static final Set<String> NEUTRAL_MESSAGES = Set.of("stream", "toList", "entrySet", "keySet", "values",
            "iterator", "toString", "trim", "strip", "intern", "clone", "plus", "stripTrailingZeros", "intValue",
            "longValue", "doubleValue", "floatValue", "shortValue", "byteValue", "booleanValue", "charValue",
            "distinct", "boxed", "toArray", "sequential", "unordered", "setScale", "describeConstable");
    /**
     * Vistas o copias de la colección entera, con cualquier argumento (E-074 ampliada en la revisión de la Fase 5):
     * un arreglo ({@code toArray(new X[0])}, {@code toArray(X[]::new)}), un iterador de lista y el contenido en otro
     * orden. Ninguna puede descartar elementos (D-088).
     */
    private static final Set<String> VIEW_MESSAGES = Set.of("toArray", "listIterator");
    /** Vistas de la colección entera en otro orden, con cualquier comparador (D-088: el rechazo lo dice). */
    private static final Set<String> REORDERING_MESSAGES = Set.of("sorted", "reversed", "descendingIterator",
            "descendingSet", "descendingMap");
    /** Mensajes que eligen un elemento del dato ({@code get(0)} lleva además un argumento relleno). */
    private static final Set<String> SELECTING_MESSAGES = Set.of("getFirst", "getLast", "next", "first", "last",
            "element", "peek", "peekFirst", "peekLast", "firstElement", "lastElement");
    /** Mensajes que eligen un elemento y lo devuelven en un {@code Optional}. */
    private static final Set<String> FINDING_MESSAGES = Set.of("findFirst", "findAny");
    /** Mensajes que sacan el valor de un {@code Optional} o de un par. */
    private static final Set<String> UNWRAPPING_MESSAGES = Set.of("orElseThrow", "getKey", "getValue");
    /** Mensajes que sacan el valor de un {@code Optional} y, si está vacío, usan una alternativa (E-082). */
    private static final Set<String> DEFAULTING_MESSAGES = Set.of("orElse", "orElseGet");
    /** Mensajes con un argumento que es identidad: {@code add(ZERO)}, {@code multiply(ONE)}, {@code substring(0)}. */
    private static final Set<String> ZERO_ARGUMENT = Set.of("add", "subtract");
    private static final Set<String> ONE_ARGUMENT = Set.of("multiply", "divide");
    /**
     * Los mismos con el neutro del dominio, por convención de nombres como {@code ZERO} y {@code ONE} (E-108):
     * {@code monto.sumar(Dinero.CERO)}, {@code cantidad.por(Cantidad.UNO)}.
     */
    private static final Set<String> DOMAIN_ZERO_ARGUMENT = Set.of("sumar", "restar", "mas", "menos");
    private static final Set<String> DOMAIN_ONE_ARGUMENT = Set.of("por", "multiplicar", "dividir", "divididoPor",
            "multiplicadoPor");
    private static final Set<String> COLLECTING = Set.of("Collectors.toList", "Collectors.toSet", "Collectors.toMap",
            "Collectors.toUnmodifiableList", "Collectors.toUnmodifiableSet", "Collectors.toUnmodifiableMap",
            "Collectors.toCollection");
    /** Mensajes con que se usa una lambda guardada en una variable local ({@code s.get()}, {@code f.apply(x)}). */
    private static final Set<String> APPLYING = Set.of("get", "call", "getAsInt", "getAsLong", "getAsDouble",
            "getAsBoolean", "apply", "applyAsInt", "applyAsLong", "applyAsDouble", "test");
    private static final Set<String> COPYING_COLLECTIONS = Set.of("ArrayList", "LinkedList", "HashSet", "LinkedHashSet",
            "TreeSet", "HashMap", "LinkedHashMap", "TreeMap", "ArrayDeque", "Vector", "EnumMap", "String");

    private static final Set<UnaryExpr.Operator> INCREMENTS = Set.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT, UnaryExpr.Operator.POSTFIX_DECREMENT);

    private final MethodDeclaration method;
    private final Set<String> instanceFields;
    private final Optional<TypeDeclaration<?>> owner;
    private final Map<String, ValueOrigin> arguments;
    private final Set<MethodDeclaration> calling;
    private final Origins origins = new Origins();

    FieldProvenance(MethodDeclaration method, Set<String> instanceFields, Optional<TypeDeclaration<?>> owner) {
        this(method, instanceFields, owner, Map.of(), Set.of(method));
    }

    /** Para un método propio llamado desde otro: sus parámetros valen lo que valen los argumentos de la llamada. */
    private FieldProvenance(MethodDeclaration method, Set<String> instanceFields, Optional<TypeDeclaration<?>> owner,
            Map<String, ValueOrigin> arguments, Set<MethodDeclaration> calling) {
        this.method = method;
        this.instanceFields = instanceFields;
        this.owner = owner;
        this.arguments = Map.copyOf(arguments);
        this.calling = Set.copyOf(calling);
    }

    /**
     * Los campos de los que sale todo lo que devuelve el método (cada {@code return} fuera de lambdas y clases
     * anónimas sale del estado propio o es relleno, y alguno sale del estado propio); vacío si no.
     */
    Set<String> returnedFields() {
        return returnedOrigin().fields();
    }

    /** Si lo que devuelve es la colección propia entera en otro orden (D-088). */
    boolean returnsReorderedState() {
        return returnedOrigin().isReordered();
    }

    /** Marca de los parámetros cuando se sigue la procedencia de un parámetro y no la de un campo (E-099). */
    private static final String PARAMETER = "\u00a7parametro:";

    /**
     * Marca de cada elemento de una colección propia entera al seguir la lambda de un {@code map}: si lo que devuelve la
     * lambda es el elemento convertido sin cambiarlo ({@code i -> i.toString()}, {@code i -> i + ""},
     * {@code String.valueOf(i)}), el resultado es la colección entera con otra forma (E-091).
     */
    private static final String ELEMENT = "\u00a7elemento";

    /**
     * Si el valor es un parámetro del método sin transformar (E-099, D-093): siguiendo alias locales, contenedores,
     * envoltorios, identidades y ramas, como para un getter; dentro de una lambda que es el argumento de
     * {@code forEach}, el parámetro de la lambda vale lo que vale el receptor ({@code varios.forEach(v -> f = v)}).
     * Un valor calculado con el parámetro ({@code f.sumar(p)}, {@code p.add(x)}, {@code new X(p)}) no lo es.
     */
    static boolean carriesParameter(MethodDeclaration method, Optional<TypeDeclaration<?>> owner, Expression value) {
        Map<String, ValueOrigin> parameters = new LinkedHashMap<>();
        method.getParameters().forEach(parameter -> parameters.put(parameter.getNameAsString(),
                ValueOrigin.ownField(PARAMETER + parameter.getNameAsString())));
        FieldProvenance provenance = new FieldProvenance(method, Set.of(), owner, parameters, Set.of(method));
        Context context = Context.start();
        Optional<Node> ancestor = value.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            if (ancestor.get() instanceof LambdaExpr lambda && lambda.getParentNode().orElse(null) instanceof MethodCallExpr call
                    && call.getNameAsString().equals("forEach") && call.getScope().isPresent()) {
                ValueOrigin element = provenance.originOf(call.getScope().get(), Context.start());
                for (Parameter parameter : lambda.getParameters()) {
                    context = context.binding(parameter.getNameAsString(), element);
                }
            }
            ancestor = ancestor.get().getParentNode();
        }
        return !provenance.originOf(value, context).fields().isEmpty();
    }

    /** Los campos propios de los que sale el valor tal cual ({@code otro.total} con {@code otro} del propio tipo, E-102). */
    Set<String> fieldsCarriedBy(Expression value) {
        return originOf(value, Context.start()).fields();
    }

    /**
     * Los campos que el método reasigna ({@code =}, fuera de lambdas y clases anónimas) solo con valores calculados: ni
     * un parámetro tal cual, ni el mismo estado con una identidad, ni un relleno, ni lo que {@code settingLike} reconoce
     * como un setter ({@code new T(p)}, D-126). Devolver un campo así es devolver el valor nuevo de una transición, no
     * leer un dato (E-094, D-141).
     */
    Set<String> recomputedFields(java.util.function.BiPredicate<Expression, String> settingLike) {
        Map<String, Boolean> calculated = new LinkedHashMap<>();
        if (method.getBody().isEmpty()) {
            return Set.of();
        }
        for (AssignExpr assignment : method.getBody().get().findAll(AssignExpr.class,
                candidate -> candidate.getOperator() == AssignExpr.Operator.ASSIGN)) {
            Optional<String> field = assignedField(assignment.getTarget());
            if (field.isEmpty()) {
                continue;
            }
            Expression value = assignment.getValue();
            boolean computed = !isNested(assignment) && !carriesParameter(method, owner, value)
                    && !settingLike.test(value, field.get()) && originOf(value, Context.start()).isOther();
            calculated.merge(field.get(), computed, Boolean::logicalAnd);
        }
        Set<String> fields = new HashSet<>();
        calculated.forEach((field, computed) -> {
            if (computed) {
                fields.add(field);
            }
        });
        return fields;
    }

    /** El campo propio que es destino de una asignación ({@code f} o {@code this.f}), o vacío. */
    private Optional<String> assignedField(Expression target) {
        if (target instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr) {
            return Optional.of(access.getNameAsString()).filter(instanceFields::contains);
        }
        if (target instanceof NameExpr name && instanceFields.contains(name.getNameAsString())
                && method.findAll(VariableDeclarator.class, variable -> variable.getNameAsString().equals(name.getNameAsString()))
                        .isEmpty()
                && method.getParameterByName(name.getNameAsString()).isEmpty()
                && !isLambdaParameter(name, name.getNameAsString())) {
            return Optional.of(name.getNameAsString());
        }
        return Optional.empty();
    }

    /**
     * Los campos enteros que el método le entrega tal cual a un parámetro funcional o portador del JDK (E-075, E-114,
     * P-29), por parámetro: {@code uso.apply(catalogo)}, {@code f.accept(reserva)}, {@code destino.add(total)},
     * {@code destino.addAll(items)}, {@code destino.put("k", total)}. A un portador también se le entrega la colección
     * entera elemento por elemento, sin elegir ({@code items.forEach(destino::add)}, un {@code for} sin condición). A una
     * función, no: pasarle cada elemento es el iterador interno, que queda afuera (P-29). Un elemento elegido por un
     * parámetro ({@code uso.apply(precios.get(libro))}) o un cálculo no es el campo tal cual.
     *
     * @param receivers los parámetros funcionales o portadores: {@code true} si es portador
     */
    Map<String, Set<String>> handedOver(Map<String, Boolean> receivers) {
        Map<String, Set<String>> handed = new LinkedHashMap<>();
        if (method.getBody().isEmpty() || receivers.isEmpty()) {
            return handed;
        }
        for (MethodCallExpr call : method.getBody().get().findAll(MethodCallExpr.class)) {
            if (insideAnonymousClass(call)) {
                continue;
            }
            if (call.getNameAsString().equals("forEach") && call.getArguments().size() == 1 && call.getScope().isPresent()
                    && call.getArgument(0) instanceof MethodReferenceExpr reference
                    && referenced(reference).filter(target -> Boolean.TRUE.equals(receivers.get(target))).isPresent()) {
                ValueOrigin iterated = originOf(call.getScope().get(), Context.start());
                if (iterated.isOwnState() && !iterated.isWrapped()) {
                    handed.computeIfAbsent(referenced(reference).get(), key -> new java.util.LinkedHashSet<>())
                            .addAll(iterated.fields());
                }
                continue;
            }
            Optional<String> receiver = call.getScope().filter(NameExpr.class::isInstance)
                    .map(scope -> scope.asNameExpr().getNameAsString()).filter(receivers::containsKey);
            if (receiver.isEmpty()) {
                continue;
            }
            boolean carrier = receivers.get(receiver.get());
            for (Expression argument : call.getArguments()) {
                ValueOrigin origin = originOf(argument, Context.start());
                if (!origin.isOwnState() && carrier) {
                    origin = wholeElement(argument).orElse(origin);
                }
                if (origin.isOwnState()) {
                    handed.computeIfAbsent(receiver.get(), key -> new java.util.LinkedHashSet<>()).addAll(origin.fields());
                }
            }
        }
        return handed;
    }

    /**
     * La variable a la que apunta una referencia a método ({@code destino::add}); JavaParser lee el nombre ambiguo como
     * un tipo, así que se acepta también un tipo simple sin paquete ni argumentos.
     */
    private static Optional<String> referenced(MethodReferenceExpr reference) {
        Expression scope = reference.getScope();
        if (scope instanceof NameExpr name) {
            return Optional.of(name.getNameAsString());
        }
        if (scope instanceof com.github.javaparser.ast.expr.TypeExpr type && type.getType().isClassOrInterfaceType()
                && type.getType().asClassOrInterfaceType().getScope().isEmpty()
                && type.getType().asClassOrInterfaceType().getTypeArguments().isEmpty()) {
            return Optional.of(type.getType().asClassOrInterfaceType().getNameAsString());
        }
        return Optional.empty();
    }

    private boolean insideAnonymousClass(Node node) {
        Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            if (ancestor.get() instanceof ObjectCreationExpr creation && creation.getAnonymousClassBody().isPresent()) {
                return true;
            }
            ancestor = ancestor.get().getParentNode();
        }
        return false;
    }

    /**
     * Si la expresión es la variable de un recorrido de toda una colección propia sin elegir (el {@code for} sobre el
     * campo, o la lambda de {@code campo.forEach}, sin condiciones, cortes ni otros ciclos en el medio ni en el cuerpo),
     * la colección entera: lo que se hace con cada elemento se hace con todos (E-074, E-085). Vacío si no.
     */
    private Optional<ValueOrigin> wholeElement(Expression expression) {
        if (!(withoutParentheses(expression) instanceof NameExpr name)) {
            return Optional.empty();
        }
        String identifier = name.getNameAsString();
        Node child = expression;
        Optional<Node> ancestor = expression.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            Node current = ancestor.get();
            if (current instanceof IfStmt || current instanceof ConditionalExpr || current instanceof WhileStmt
                    || current instanceof DoStmt || current instanceof ForStmt || current instanceof SwitchExpr
                    || current instanceof com.github.javaparser.ast.stmt.SwitchStmt) {
                return Optional.empty();
            }
            if (current instanceof ForEachStmt loop) {
                boolean itsVariable = loop.getVariable().getVariables().stream()
                        .anyMatch(variable -> variable.getNameAsString().equals(identifier));
                return itsVariable && child == loop.getBody() && choosesNothing(loop.getBody())
                        ? wholeCollection(loop.getIterable()) : Optional.empty();
            }
            if (current instanceof LambdaExpr lambda) {
                boolean itsParameter = lambda.getParameters().size() == 1
                        && lambda.getParameter(0).getNameAsString().equals(identifier);
                return itsParameter && choosesNothing(lambda.getBody())
                        && lambda.getParentNode().orElse(null) instanceof MethodCallExpr call
                        && call.getNameAsString().equals("forEach") && call.getScope().isPresent()
                        ? wholeCollection(call.getScope().get()) : Optional.empty();
            }
            child = current;
            ancestor = current.getParentNode();
        }
        return Optional.empty();
    }

    private Optional<ValueOrigin> wholeCollection(Expression iterated) {
        ValueOrigin origin = originOf(iterated, Context.start());
        return origin.isOwnState() && !origin.isWrapped() ? Optional.of(origin) : Optional.empty();
    }

    /** Un cuerpo de recorrido sin condiciones, cortes, otros ciclos ni excepciones: no elige elementos. */
    private static boolean choosesNothing(Node body) {
        return body.findAll(Node.class, node -> node instanceof IfStmt || node instanceof ConditionalExpr
                || node instanceof com.github.javaparser.ast.stmt.BreakStmt
                || node instanceof com.github.javaparser.ast.stmt.ContinueStmt || node instanceof ReturnStmt
                || node instanceof com.github.javaparser.ast.stmt.ThrowStmt || node instanceof WhileStmt
                || node instanceof DoStmt || node instanceof ForStmt || node instanceof ForEachStmt
                || node instanceof com.github.javaparser.ast.stmt.SwitchStmt || node instanceof SwitchExpr).isEmpty();
    }

    /** Lo que vale todo lo que devuelve el método, junto. */
    private ValueOrigin returnedOrigin() {
        if (method.getType().isVoidType() || method.getBody().isEmpty()) {
            return ValueOrigin.other();
        }
        ValueOrigin origin = ValueOrigin.filler();
        for (ReturnStmt returned : method.getBody().get().findAll(ReturnStmt.class)) {
            if (isNested(returned) || returned.getExpression().isEmpty() || isNullBranch(returned)) {
                continue;
            }
            if (isChosenInLoop(returned)) {
                return ValueOrigin.other();
            }
            origin = origin.joinedWith(originOf(returned.getExpression().get(), Context.start()));
        }
        return origin;
    }

    private boolean isNested(Node node) {
        Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            if (ancestor.get() instanceof LambdaExpr || ancestor.get() instanceof ObjectCreationExpr creation
                    && creation.getAnonymousClassBody().isPresent()) {
                return true;
            }
            ancestor = ancestor.get().getParentNode();
        }
        return false;
    }

    private ValueOrigin originOf(Expression expression, Context context) {
        ValueOrigin origin = expression.accept(origins, context);
        return origin == null ? ValueOrigin.other() : origin;
    }

    private ValueOrigin joined(List<? extends Expression> expressions, Context context) {
        ValueOrigin origin = ValueOrigin.filler();
        for (Expression expression : expressions) {
            origin = origin.joinedWith(originOf(expression, context));
        }
        return origin;
    }

    /**
     * Lo que vale un nombre: un parámetro de una lambda que se está siguiendo, una variable local (por sus valores),
     * un parámetro (lo que recibió en la llamada que se sigue, el propio objeto si es del propio tipo, o algo
     * ajeno), un campo propio o una constante.
     */
    private ValueOrigin originOfName(NameExpr name, Context context) {
        String identifier = name.getNameAsString();
        Optional<ValueOrigin> bound = context.bound(identifier);
        if (bound.isPresent()) {
            return bound.get();
        }
        if (isLambdaParameter(name, identifier)) {
            return ValueOrigin.other();
        }
        Optional<VariableDeclarator> local = method.findAll(VariableDeclarator.class,
                variable -> variable.getNameAsString().equals(identifier)).stream().findFirst();
        if (local.isPresent()) {
            if (!context.visiting().add(local.get())) {
                return ValueOrigin.filler();
            }
            try {
                return originOfLocal(local.get(), context);
            } finally {
                context.visiting().remove(local.get());
            }
        }
        Optional<Parameter> parameter = method.getParameters().stream()
                .filter(candidate -> candidate.getNameAsString().equals(identifier)).findFirst();
        if (parameter.isPresent()) {
            return originOfParameter(parameter.get());
        }
        if (instanceFields.contains(identifier)) {
            return ValueOrigin.ownField(identifier);
        }
        return isConstantName(identifier) ? ValueOrigin.filler() : ValueOrigin.other();
    }

    /** Un parámetro no es relleno; si es del propio tipo, es "el propio objeto" (E-083). */
    private ValueOrigin originOfParameter(Parameter parameter) {
        if (arguments.containsKey(parameter.getNameAsString())) {
            return arguments.get(parameter.getNameAsString());
        }
        return isOwnType(parameter.getType().isClassOrInterfaceType()
                ? parameter.getType().asClassOrInterfaceType().getNameAsString() : "") ? ValueOrigin.self() : ValueOrigin.other();
    }

    private boolean isOwnType(String simpleName) {
        return owner.filter(type -> type.getNameAsString().equals(simpleName)).isPresent();
    }

    private boolean isLambdaParameter(Node node, String identifier) {
        return node.findAncestor(LambdaExpr.class).stream().flatMap(lambda -> lambda.getParameters().stream())
                .anyMatch(parameter -> parameter.getNameAsString().equals(identifier));
    }

    private ValueOrigin originOfLocal(VariableDeclarator local, Context context) {
        Optional<ForEachStmt> loop = local.getParentNode().filter(VariableDeclarationExpr.class::isInstance)
                .flatMap(Node::getParentNode).filter(ForEachStmt.class::isInstance).map(ForEachStmt.class::cast);
        if (loop.isPresent()) {
            return originOf(loop.get().getIterable(), context).element();
        }
        String identifier = local.getNameAsString();
        if (local.getInitializer().filter(FieldProvenance::isEmptyCollection).isPresent()) {
            return copiedInto(identifier, context);
        }
        ValueOrigin origin = local.getInitializer().map(initial -> originOf(initial, context)).orElse(ValueOrigin.filler());
        for (AssignExpr assignment : method.findAll(AssignExpr.class, candidate -> candidate.getTarget().isNameExpr()
                && candidate.getTarget().asNameExpr().getNameAsString().equals(identifier))) {
            origin = origin.joinedWith(originOfAssignment(assignment, context));
        }
        boolean stepped = !method.findAll(UnaryExpr.class, candidate -> INCREMENTS.contains(candidate.getOperator()) && candidate.getExpression().isNameExpr()
                && candidate.getExpression().asNameExpr().getNameAsString().equals(identifier)).isEmpty();
        return stepped ? ValueOrigin.other() : origin;
    }

    /** Mensajes que meten en una colección local todo lo que reciben. */
    private static final Set<String> ADDING_ALL = Set.of("addAll", "putAll");
    /** Mensajes que meten en una colección local un elemento (el último argumento; en {@code put}, con clave fija). */
    private static final Set<String> ADDING_ONE = Set.of("add", "addFirst", "addLast", "offer", "offerFirst", "offerLast",
            "push", "put");
    /** Mensajes a una colección local que no le cambian el contenido (ordenarla no descarta nada, D-088). */
    private static final Set<String> READING = Set.of("size", "isEmpty", "contains", "containsKey", "containsValue", "get",
            "getFirst", "getLast", "stream", "iterator", "forEach", "toString", "equals", "hashCode", "indexOf",
            "lastIndexOf", "subList", "keySet", "values", "entrySet", "toArray", "sort", "reversed", "peek", "element",
            "first", "last");

    /** {@code new ArrayList<>()}, {@code new HashMap<>()}...: una colección del JDK vacía, para llenarla en el método. */
    private static boolean isEmptyCollection(Expression initial) {
        return initial instanceof ObjectCreationExpr creation && creation.getArguments().isEmpty()
                && creation.getAnonymousClassBody().isEmpty() && !creation.getType().getNameAsString().equals("String")
                && COPYING_COLLECTIONS.contains(creation.getType().getNameAsString());
    }

    /**
     * Lo que vale una colección local que nace vacía, por lo que se le mete (E-074, E-085): {@code addAll(f)} la vuelve
     * la colección {@code f}; {@code add(f)}, un contenedor armado con {@code f}; {@code add(e)} con {@code e} cada
     * elemento de una colección propia recorrida sin elegir, o {@code f.forEach(copia::add)}, la colección entera. Un
     * mensaje que quita o reemplaza elementos, o meter otra cosa, la vuelve otra cosa; sin nada adentro también.
     */
    private ValueOrigin copiedInto(String identifier, Context context) {
        ValueOrigin origin = ValueOrigin.filler();
        boolean filled = false;
        for (MethodCallExpr call : method.findAll(MethodCallExpr.class, candidate -> candidate.getScope()
                .filter(scope -> scope instanceof NameExpr name && name.getNameAsString().equals(identifier)).isPresent())) {
            String name = call.getNameAsString();
            if (ADDING_ALL.contains(name) && call.getArguments().size() == 1) {
                origin = origin.joinedWith(originOf(call.getArgument(0), context));
                filled = true;
            } else if (ADDING_ONE.contains(name) && !call.getArguments().isEmpty()
                    && (!name.equals("put") || call.getArguments().size() == 2
                            && originOf(call.getArgument(0), context).isFiller())) {
                Expression added = call.getArgument(call.getArguments().size() - 1);
                ValueOrigin element = wholeElement(added).orElseGet(() -> originOf(added, context).wrapped());
                origin = origin.joinedWith(element);
                filled = true;
            } else if (!READING.contains(name)) {
                return ValueOrigin.other();
            }
        }
        for (MethodReferenceExpr reference : method.findAll(MethodReferenceExpr.class,
                candidate -> referenced(candidate).filter(identifier::equals).isPresent())) {
            Optional<Expression> iterated = reference.getParentNode().filter(MethodCallExpr.class::isInstance)
                    .map(MethodCallExpr.class::cast).filter(call -> call.getNameAsString().equals("forEach"))
                    .flatMap(MethodCallExpr::getScope);
            Optional<ValueOrigin> whole = iterated.flatMap(this::wholeCollection);
            if (!ADDING_ONE.contains(reference.getIdentifier()) || whole.isEmpty()) {
                return ValueOrigin.other();
            }
            origin = origin.joinedWith(whole.get());
            filled = true;
        }
        return filled ? origin : ValueOrigin.other();
    }

    /** {@code a = f} vale lo que vale {@code f}; {@code u += f} fuera de un ciclo es {@code 0 + f}; en un ciclo, acumula. */
    private ValueOrigin originOfAssignment(AssignExpr assignment, Context context) {
        if (assignment.getOperator() == AssignExpr.Operator.ASSIGN) {
            return originOf(assignment.getValue(), context);
        }
        boolean additive = assignment.getOperator() == AssignExpr.Operator.PLUS
                || assignment.getOperator() == AssignExpr.Operator.MINUS;
        boolean inLoop = insideLoop(assignment);
        return additive && !inLoop ? originOf(assignment.getValue(), context) : ValueOrigin.other();
    }

    /**
     * Un método propio vale lo que devuelve con los argumentos de esta llamada (E-084): un método identidad
     * ({@code mismo(x) { return x; }}) devuelve lo que recibe; uno que devuelve un campo, el campo. Todos los
     * métodos propios con ese nombre y aridad cuentan (el peor gana); una recursión es otra cosa.
     */
    private ValueOrigin originOfOwnCall(MethodCallExpr call, Context context) {
        List<MethodDeclaration> candidates = owner.map(type -> type.getMethodsByName(call.getNameAsString())).orElse(List.of())
                .stream().filter(candidate -> candidate.getParameters().size() == call.getArguments().size()).toList();
        if (candidates.isEmpty()) {
            return ValueOrigin.other();
        }
        ValueOrigin origin = ValueOrigin.filler();
        for (MethodDeclaration candidate : candidates) {
            if (calling.contains(candidate)) {
                return ValueOrigin.other();
            }
            Map<String, ValueOrigin> received = new HashMap<>();
            for (int i = 0; i < call.getArguments().size(); i++) {
                received.put(candidate.getParameter(i).getNameAsString(), originOf(call.getArgument(i), context));
            }
            Set<MethodDeclaration> deeper = new HashSet<>(calling);
            deeper.add(candidate);
            origin = origin.joinedWith(new FieldProvenance(candidate, instanceFields, owner, received, deeper).returnedOrigin());
        }
        return origin;
    }

    /** Lo que devuelve una lambda con sus parámetros ligados a esos valores; si no devuelve nada, otra cosa. */
    private ValueOrigin resultOf(LambdaExpr lambda, List<ValueOrigin> values, Context context) {
        if (lambda.getParameters().size() != values.size()) {
            return ValueOrigin.other();
        }
        Context inside = context;
        for (int i = 0; i < values.size(); i++) {
            inside = inside.binding(lambda.getParameter(i).getNameAsString(), values.get(i));
        }
        if (lambda.getExpressionBody().isPresent()) {
            return originOf(lambda.getExpressionBody().get(), inside);
        }
        List<ReturnStmt> returns = lambda.getBody().findAll(ReturnStmt.class, returned -> returned.findAncestor(LambdaExpr.class)
                .filter(lambda::equals).isPresent() && returned.getExpression().isPresent());
        if (returns.isEmpty()) {
            return ValueOrigin.other();
        }
        ValueOrigin origin = ValueOrigin.filler();
        for (ReturnStmt returned : returns) {
            origin = origin.joinedWith(originOf(returned.getExpression().get(), inside));
        }
        return origin;
    }

    /** Una lambda de un parámetro que lo devuelve tal cual ({@code c -> c}, {@code c -> { return c; }}). */
    private static boolean isIdentity(LambdaExpr lambda) {
        if (lambda.getParameters().size() != 1) {
            return false;
        }
        String parameter = lambda.getParameter(0).getNameAsString();
        Optional<Expression> body = lambda.getExpressionBody().or(() -> lambda.getBody() instanceof BlockStmt block
                && block.getStatements().size() == 1 && block.getStatement(0) instanceof ReturnStmt returned
                ? returned.getExpression() : Optional.empty());
        return body.map(FieldProvenance::withoutParentheses)
                .filter(expression -> expression instanceof NameExpr name && name.getNameAsString().equals(parameter))
                .isPresent();
    }

    private static Expression withoutParentheses(Expression expression) {
        Expression inner = expression;
        while (inner instanceof EnclosedExpr enclosed) {
            inner = enclosed.getInner();
        }
        return inner;
    }

    /**
     * Si la expresión es un chequeo de null ({@code x == null}, {@code x != null}, en cualquier orden) sobre algo del
     * estado propio, el valor chequeado y si la condición es "es null"; vacío si no.
     */
    private Optional<Boolean> nullCheckOnOwnState(Expression condition) {
        if (!(withoutParentheses(condition) instanceof BinaryExpr comparison)
                || comparison.getOperator() != BinaryExpr.Operator.EQUALS
                && comparison.getOperator() != BinaryExpr.Operator.NOT_EQUALS) {
            return Optional.empty();
        }
        Expression checked = comparison.getRight() instanceof NullLiteralExpr ? comparison.getLeft()
                : comparison.getLeft() instanceof NullLiteralExpr ? comparison.getRight() : null;
        if (checked == null || !originOf(checked, Context.start()).isOwnState()) {
            return Optional.empty();
        }
        return Optional.of(comparison.getOperator() == BinaryExpr.Operator.EQUALS);
    }

    /**
     * Un {@code return} que solo corre si un valor del estado propio es null: dentro del {@code if (f == null)},
     * del {@code else} de un {@code if (f != null)}, o después de un {@code if (f != null)} sin {@code else} en el
     * mismo bloque (E-082). Lo que devuelve es el valor por defecto de un getter: relleno.
     */
    private boolean isNullBranch(ReturnStmt returned) {
        Node child = returned;
        Optional<Node> ancestor = returned.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            if (ancestor.get() instanceof IfStmt branch) {
                Optional<Boolean> isNull = nullCheckOnOwnState(branch.getCondition());
                boolean inThen = branch.getThenStmt() == child;
                Node current = child;
                boolean inElse = branch.getElseStmt().filter(other -> other == current).isPresent();
                if (isNull.isPresent() && (isNull.get() && inThen || !isNull.get() && inElse)) {
                    return true;
                }
            }
            if (ancestor.get() instanceof BlockStmt block && followsNonNullGuard(block, child)) {
                return true;
            }
            child = ancestor.get();
            ancestor = child.getParentNode();
        }
        return false;
    }

    private boolean followsNonNullGuard(BlockStmt block, Node statement) {
        for (Statement earlier : block.getStatements()) {
            if (earlier == statement) {
                return false;
            }
            if (earlier instanceof IfStmt guard && guard.getElseStmt().isEmpty() && endsReturning(guard.getThenStmt())
                    && nullCheckOnOwnState(guard.getCondition()).filter(isNull -> !isNull).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static boolean endsReturning(Statement statement) {
        return statement instanceof ReturnStmt || statement instanceof BlockStmt block
                && block.getStatements().getLast().filter(ReturnStmt.class::isInstance).isPresent();
    }

    private static String withoutJdkPackage(String scope) {
        return scope.replaceFirst("^java\\.(util\\.stream|util\\.function|util|lang|math)\\.", "");
    }

    private static boolean isConstantName(String identifier) {
        return identifier.matches("[A-Z][A-Z0-9_]*");
    }

    private static boolean isNeutralLiteral(Expression operand, String pattern) {
        return operand instanceof LiteralExpr && operand.toString().replaceAll("[lLdDfF]$", "").matches(pattern);
    }

    /** Un literal entero tan grande que ninguna colección lo alcanza ({@code 2147483647}, {@code 9223372036854775807L}). */
    private static boolean isAtLeastIntegerMaximum(Expression expression) {
        if (!(expression instanceof IntegerLiteralExpr || expression instanceof LongLiteralExpr)) {
            return false;
        }
        try {
            return new BigInteger(expression.toString().replaceAll("[lL_]", "")).compareTo(
                    BigInteger.valueOf(Integer.MAX_VALUE)) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean names(Expression expression, String constant) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(constant)
                || expression instanceof FieldAccessExpr access && access.getNameAsString().equals(constant);
    }

    /**
     * Lo que se arrastra al seguir una expresión: las variables locales que ya se están siguiendo (para no entrar en
     * ciclos) y los parámetros de las lambdas ligados a un valor.
     */
    private record Context(Set<Node> visiting, Map<String, ValueOrigin> lambdaParameters) {

        static Context start() {
            return new Context(new HashSet<>(), Map.of());
        }

        Optional<ValueOrigin> bound(String identifier) {
            return Optional.ofNullable(lambdaParameters.get(identifier));
        }

        Context binding(String identifier, ValueOrigin value) {
            Map<String, ValueOrigin> extended = new LinkedHashMap<>(lambdaParameters);
            extended.put(identifier, value);
            return new Context(visiting, extended);
        }
    }

    /** El visitor de las formas de expresión. */
    private final class Origins extends GenericVisitorWithDefaults<ValueOrigin, Context> {

        @Override
        public ValueOrigin defaultAction(Node node, Context context) {
            return node instanceof LiteralExpr ? ValueOrigin.filler() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(NameExpr name, Context context) {
            return originOfName(name, context);
        }

        @Override
        public ValueOrigin visit(ThisExpr self, Context context) {
            return self.getTypeName().isEmpty() ? ValueOrigin.self() : ValueOrigin.other();
        }

        /** {@code this.f}, {@code yo.f}, {@code otro.f}, {@code new Propio(...).f}: un campo del propio tipo (E-083). */
        @Override
        public ValueOrigin visit(FieldAccessExpr access, Context context) {
            if (instanceFields.contains(access.getNameAsString()) && originOf(access.getScope(), context).isSelf()) {
                return ValueOrigin.ownField(access.getNameAsString());
            }
            return isConstantName(access.getNameAsString()) ? ValueOrigin.filler() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(EnclosedExpr enclosed, Context context) {
            return originOf(enclosed.getInner(), context);
        }

        @Override
        public ValueOrigin visit(CastExpr cast, Context context) {
            return originOf(cast.getExpression(), context);
        }

        @Override
        public ValueOrigin visit(AssignExpr assignment, Context context) {
            return originOf(assignment.getValue(), context);
        }

        /** Las dos ramas; si la condición es un chequeo de null sobre el estado propio, la rama del null es relleno (E-082). */
        @Override
        public ValueOrigin visit(ConditionalExpr conditional, Context context) {
            Optional<Boolean> isNull = nullCheckOnOwnState(conditional.getCondition());
            ValueOrigin whenTrue = isNull.filter(Boolean::booleanValue).isPresent() ? ValueOrigin.filler()
                    : originOf(conditional.getThenExpr(), context);
            ValueOrigin whenFalse = isNull.filter(value -> !value).isPresent() ? ValueOrigin.filler()
                    : originOf(conditional.getElseExpr(), context);
            return whenTrue.joinedWith(whenFalse);
        }

        @Override
        public ValueOrigin visit(SwitchExpr switchExpr, Context context) {
            ValueOrigin origin = ValueOrigin.filler();
            for (var entry : switchExpr.getEntries()) {
                if (entry.getStatements().size() == 1 && entry.getStatement(0) instanceof ExpressionStmt result) {
                    origin = origin.joinedWith(originOf(result.getExpression(), context));
                }
                for (YieldStmt yield : entry.findAll(YieldStmt.class)) {
                    origin = origin.joinedWith(originOf(yield.getExpression(), context));
                }
            }
            return origin;
        }

        @Override
        public ValueOrigin visit(UnaryExpr unary, Context context) {
            if (unary.getOperator() == UnaryExpr.Operator.PLUS) {
                return originOf(unary.getExpression(), context);
            }
            Expression inner = withoutParentheses(unary.getExpression());
            if (unary.getOperator() == UnaryExpr.Operator.MINUS && inner instanceof UnaryExpr nested
                    && nested.getOperator() == UnaryExpr.Operator.MINUS) {
                return originOf(nested.getExpression(), context);
            }
            return ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(BinaryExpr binary, Context context) {
            Expression left = binary.getLeft();
            Expression right = binary.getRight();
            return switch (binary.getOperator()) {
                case PLUS -> isNeutralLiteral(right, "0+(\\.0*)?|\"\"") ? originOf(left, context)
                        : isNeutralLiteral(left, "0+(\\.0*)?|\"\"") ? originOf(right, context) : ValueOrigin.other();
                case MINUS -> isNeutralLiteral(right, "0+(\\.0*)?") ? originOf(left, context) : ValueOrigin.other();
                case MULTIPLY -> isNeutralLiteral(right, "1(\\.0*)?") ? originOf(left, context)
                        : isNeutralLiteral(left, "1(\\.0*)?") ? originOf(right, context) : ValueOrigin.other();
                case DIVIDE -> isNeutralLiteral(right, "1(\\.0*)?") ? originOf(left, context) : ValueOrigin.other();
                default -> ValueOrigin.other();
            };
        }

        @Override
        public ValueOrigin visit(ArrayAccessExpr access, Context context) {
            return originOf(access.getIndex(), context).isFiller() ? originOf(access.getName(), context).picked() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(ArrayCreationExpr creation, Context context) {
            return creation.getInitializer().map(values -> originOf(values, context)).orElse(ValueOrigin.other());
        }

        @Override
        public ValueOrigin visit(ArrayInitializerExpr values, Context context) {
            return joined(values.getValues(), context).wrapped();
        }

        /** Una copia de una colección vale lo copiado; una instancia nueva del propio tipo es "el propio objeto" (E-083). */
        @Override
        public ValueOrigin visit(ObjectCreationExpr creation, Context context) {
            if (creation.getAnonymousClassBody().isPresent()) {
                return ValueOrigin.other();
            }
            String type = creation.getType().getNameAsString();
            if (COPYING_COLLECTIONS.contains(type) && creation.getArguments().size() == 1) {
                return originOf(creation.getArgument(0), context);
            }
            return isOwnType(type) ? ValueOrigin.self() : ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(LambdaExpr lambda, Context context) {
            return ValueOrigin.other();
        }

        @Override
        public ValueOrigin visit(MethodCallExpr call, Context context) {
            String name = call.getNameAsString();
            Optional<Expression> scope = call.getScope();
            if (scope.isEmpty() || originOf(scope.get(), context).isSelf()) {
                return originOfOwnCall(call, context);
            }
            String qualified = withoutJdkPackage(scope.get().toString()) + "." + name;
            if (CONTAINING_STATICS.contains(qualified)) {
                return joined(call.getArguments(), context).wrapped();
            }
            if (NULL_DEFAULT_STATICS.contains(qualified) && !call.getArguments().isEmpty()) {
                ValueOrigin first = originOf(call.getArgument(0), context);
                return first.isOwnState() ? first : joined(call.getArguments(), context);
            }
            if (WRAPPING_STATICS.contains(qualified)) {
                return joined(call.getArguments(), context);
            }
            if (IDEMPOTENT_STATICS.contains(qualified)) {
                ValueOrigin origin = joined(call.getArguments(), context);
                boolean allOwn = call.getArguments().stream().allMatch(argument -> originOf(argument, context).isOwnState());
                return allOwn ? origin : ValueOrigin.other();
            }
            Optional<ValueOrigin> applied = appliedLocalLambda(scope.get(), call, context);
            if (applied.isPresent()) {
                return applied.get();
            }
            if (name.equals("negate") && call.getArguments().isEmpty() && scope.get() instanceof MethodCallExpr inner
                    && inner.getNameAsString().equals("negate") && inner.getArguments().isEmpty()) {
                return inner.getScope().map(value -> originOf(value, context)).orElse(ValueOrigin.other());
            }
            ValueOrigin receiver = originOf(scope.get(), context);
            if (receiver.isOther() || receiver.isFiller()) {
                return ValueOrigin.other();
            }
            return messageTo(receiver, call, context);
        }

        /** Lo que devuelve un mensaje a un valor del estado propio o del propio objeto envuelto. */
        private ValueOrigin messageTo(ValueOrigin receiver, MethodCallExpr call, Context context) {
            String name = call.getNameAsString();
            boolean neutralArguments = call.getArguments().stream()
                    .allMatch(argument -> originOf(argument, context).isFiller() || originOf(argument, context).isOwnState());
            if (DEFAULTING_MESSAGES.contains(name) && call.getArguments().size() == 1) {
                return receiver.unwrapped();
            }
            if (name.equals("get") && call.getArguments().isEmpty() || UNWRAPPING_MESSAGES.contains(name) && neutralArguments) {
                return receiver.unwrapped();
            }
            if (name.equals("get") && call.getArguments().size() == 1 && originOf(call.getArgument(0), context).isFiller()) {
                return receiver.picked();
            }
            if (SELECTING_MESSAGES.contains(name) && call.getArguments().isEmpty()) {
                return receiver.element();
            }
            if (FINDING_MESSAGES.contains(name) && call.getArguments().isEmpty()) {
                return receiver.element().wrapped();
            }
            if ((name.equals("map") || name.equals("filter")) && call.getArguments().size() == 1
                    && call.getArgument(0) instanceof LambdaExpr lambda) {
                return passedThrough(receiver, name, lambda, context);
            }
            if (VIEW_MESSAGES.contains(name)) {
                return receiver;
            }
            if (REORDERING_MESSAGES.contains(name)) {
                return receiver.reordered();
            }
            if (isWholeRange(receiver, call, context)) {
                return receiver;
            }
            if (NEUTRAL_MESSAGES.contains(name) && neutralArguments) {
                return receiver;
            }
            if (call.getArguments().size() == 1 && (ZERO_ARGUMENT.contains(name) && names(call.getArgument(0), "ZERO")
                    || ONE_ARGUMENT.contains(name) && names(call.getArgument(0), "ONE")
                    || DOMAIN_ZERO_ARGUMENT.contains(name) && names(call.getArgument(0), "CERO")
                    || DOMAIN_ONE_ARGUMENT.contains(name) && names(call.getArgument(0), "UNO")
                    || name.equals("substring") && isNeutralLiteral(call.getArgument(0), "0")
                    || name.equals("concat") && isNeutralLiteral(call.getArgument(0), "\"\""))) {
                return receiver;
            }
            if (name.equals("collect") && call.getArguments().size() == 1
                    && call.getArgument(0) instanceof MethodCallExpr collector && COLLECTING.contains(withoutJdkPackage(
                            collector.getScope().map(Expression::toString).orElse("")) + "." + collector.getNameAsString())) {
                return receiver;
            }
            return ValueOrigin.other();
        }

        /**
         * Un tramo que no puede descartar elementos es la colección entera (D-088): {@code subList(0, f.size())},
         * {@code skip(0)}, {@code limit(f.size())} y {@code limit(Long.MAX_VALUE)}. Un tramo con un límite real o con un
         * parámetro ({@code subList(0, 3)}, {@code limit(cuantas)}, {@code skip(1)}) elige elementos: no es una vista.
         */
        private boolean isWholeRange(ValueOrigin receiver, MethodCallExpr call, Context context) {
            String name = call.getNameAsString();
            if (name.equals("subList") && call.getArguments().size() == 2) {
                return isNeutralLiteral(withoutParentheses(call.getArgument(0)), "0+")
                        && isSizeOf(receiver, call.getArgument(1), context);
            }
            if (name.equals("skip") && call.getArguments().size() == 1) {
                return isNeutralLiteral(withoutParentheses(call.getArgument(0)), "0+");
            }
            if (name.equals("limit") && call.getArguments().size() == 1) {
                Expression limit = withoutParentheses(call.getArgument(0));
                return names(limit, "MAX_VALUE") || isAtLeastIntegerMaximum(limit) || isSizeOf(receiver, limit, context);
            }
            return false;
        }

        /** {@code f.size()}, {@code f.count()} o {@code f.length} del mismo campo que el receptor. */
        private boolean isSizeOf(ValueOrigin receiver, Expression argument, Context context) {
            Expression size = withoutParentheses(argument);
            Optional<Expression> measured = size instanceof MethodCallExpr call && call.getArguments().isEmpty()
                    && (call.getNameAsString().equals("size") || call.getNameAsString().equals("count")) ? call.getScope()
                    : size instanceof FieldAccessExpr access && access.getNameAsString().equals("length")
                            ? Optional.of(access.getScope()) : Optional.empty();
            return measured.map(expression -> originOf(expression, context))
                    .filter(ValueOrigin::isOwnState).filter(origin -> origin.fields().equals(receiver.fields())).isPresent();
        }

        /**
         * {@code map}/{@code filter} con una lambda (E-084): una identidad, o un filtro constante, deja pasar el valor;
         * un filtro sobre un contenedor armado con el estado propio también (devuelve ese estado o nada). Un
         * {@code map} que no es identidad vale lo que devuelve la lambda con cada elemento; sobre una colección propia,
         * eso es comportamiento.
         */
        private ValueOrigin passedThrough(ValueOrigin receiver, String name, LambdaExpr lambda, Context context) {
            if (isIdentity(lambda)) {
                return receiver;
            }
            if (name.equals("map") && receiver.isOwnState() && !receiver.isWrapped() && lambda.getParameters().size() == 1) {
                ValueOrigin converted = resultOf(lambda, List.of(ValueOrigin.ownField(ELEMENT)), context);
                if (converted.isOwnState() && !converted.isWrapped() && converted.fields().equals(Set.of(ELEMENT))) {
                    return receiver;
                }
            }
            ValueOrigin element = receiver.element();
            if (name.equals("filter")) {
                boolean constant = lambda.getExpressionBody().map(body -> originOf(body, context.binding(
                        lambda.getParameters().isEmpty() ? "" : lambda.getParameter(0).getNameAsString(),
                        ValueOrigin.other())).isFiller()).orElse(false);
                return constant || receiver.isWrapped() ? receiver : ValueOrigin.other();
            }
            if (element.isOther()) {
                return ValueOrigin.other();
            }
            ValueOrigin result = resultOf(lambda, List.of(element), context);
            return result.isOther() ? ValueOrigin.other() : result.wrapped();
        }

        /**
         * {@code f.apply(x)} o {@code s.get()} de una variable local inicializada con una lambda: lo que devuelve la
         * lambda con sus parámetros ligados a los argumentos ({@code Function<X, X> f = c -> c} es una identidad).
         */
        private Optional<ValueOrigin> appliedLocalLambda(Expression scope, MethodCallExpr call, Context context) {
            if (!APPLYING.contains(call.getNameAsString()) || !(scope instanceof NameExpr local)) {
                return Optional.empty();
            }
            Optional<LambdaExpr> lambda = method.findAll(VariableDeclarator.class,
                            variable -> variable.getNameAsString().equals(local.getNameAsString())).stream().findFirst()
                    .flatMap(VariableDeclarator::getInitializer)
                    .filter(LambdaExpr.class::isInstance).map(LambdaExpr.class::cast)
                    .filter(candidate -> candidate.getParameters().size() == call.getArguments().size());
            return lambda.map(found -> resultOf(found,
                    call.getArguments().stream().map(argument -> originOf(argument, context)).toList(), context));
        }
    }

    /** Un elemento devuelto desde un {@code for} que lo eligió con una condición es una búsqueda, no un getter. */
    private boolean isChosenInLoop(ReturnStmt returned) {
        return returned.findAncestor(IfStmt.class).filter(method::isAncestorOf).filter(this::insideLoop).isPresent();
    }

    /** Si el nodo está dentro de un ciclo del método. */
    private boolean insideLoop(Node node) {
        Optional<Node> ancestor = node.getParentNode();
        while (ancestor.isPresent() && ancestor.get() != method) {
            Node current = ancestor.get();
            if (current instanceof ForStmt || current instanceof ForEachStmt || current instanceof WhileStmt
                    || current instanceof DoStmt) {
                return true;
            }
            ancestor = current.getParentNode();
        }
        return false;
    }
}
