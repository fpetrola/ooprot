package com.github.fpetrola.ooprot.rules.body;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.ArrayAccessExpr;
import com.github.javaparser.ast.expr.ArrayCreationExpr;
import com.github.javaparser.ast.expr.ArrayInitializerExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * {@code TYPE_DISPATCH} (tramo 8a): el despacho por tipo escrito sin construcciones de tipo, que {@code BODY_SUBSET} no ve.
 * Cinco formas, cada una con su subcódigo:
 * <ul>
 * <li>{@code DISCRIMINATOR_CHAIN} (E-009, E-010): el mismo discriminador comparado contra dos o más constantes distintas
 *     en dos o más decisiones (cadena de {@code if}, {@code if} sucesivos, {@code switch} de sentencia o de expresión,
 *     ternarios anidados), dentro de un miembro o, si es un campo propio, repartidas en los métodos del tipo. Con un
 *     texto, un carácter, un enum o un value object con sus constantes es {@code error}; con un entero contra literales,
 *     señal {@code human_review}: los casos base y los plurales tienen la misma forma (D-138).</li>
 * <li>{@code FUNCTION_MAP} (E-010): un {@code Map} cuyos valores son funciones del JDK ({@code java.util.function},
 *     {@code Runnable}, {@code Callable}) en un campo, un parámetro, un retorno o una local: el {@code switch} escrito
 *     como tabla.</li>
 * <li>{@code FLAG_BRANCH} (E-012, P-25): una rama (un {@code if}, un ternario, un bucle o la guarda de un {@code case})
 *     que decide con un mensaje booleano de un rol que todos sus implementadores (dos o más) contestan con una constante,
 *     no todas iguales. También la guarda {@code if (!estado.admiteCambios()) throw ...} (decisión del usuario, P-25).
 *     {@code error} si {@code replaceConditionalWithPolymorphism} puede plegar las respuestas (cada una es
 *     {@code return literal;}); si alguna es una constante disfrazada, señal.</li>
 * <li>{@code LABEL_COMPARISON} (E-111, E-113): comparar contra una constante, en una igualdad o un {@code switch}, la
 *     respuesta de un mensaje de un rol que cada implementador contesta con una constante distinta (la etiqueta de
 *     {@code TYPE_LABEL}). {@code error} con literales que el refactoring pliega; con un value object constante
 *     ({@code UNFOLDABLE_TEST}), señal.</li>
 * <li>{@code IMPLEMENTOR_EQUALITY} (E-105 resto): comparar con {@code equals} un objeto del tipo de un rol con un
 *     {@code new} de un implementador que tiene igualdad propia (un record, o {@code equals} escrito): la pregunta por el
 *     tipo de {@code EQUALS_NEW_OBJECT} cuando el implementador sí compara.</li>
 * </ul>
 * No es despacho (casos legítimos vecinos): una regla de negocio ({@code if (saldo.cubre(importe))}), un rango
 * ({@code edad >= 18}), una sola comparación con una constante, la pertenencia a un conjunto en una sola condición
 * ({@code dia == SABADO || dia == DOMINGO}), la igualdad entre valores que no son constantes, la bandera que algún
 * implementador calcula con su estado, reenviar la bandera sin ramificar, y el {@code equals} de un value object. Las
 * invariantes del constructor no cuentan. Determinística salvo la severidad del entero.
 *
 * <p>Deuda previa: {@code replaceConditionalWithPolymorphism} la tolera mientras la salda de a un método por vez (D-118,
 * extendida a {@code DISCRIMINATOR_CHAIN}, {@code FLAG_BRANCH} y {@code LABEL_COMPARISON}).
 *
 * <p><b>Evasión más barata</b>: guardar la bandera o la etiqueta en una local antes de ramificar, pasar el discriminador a
 * un privado por parámetro (E-151), o un value object que calcula su bandera desde un texto con una sola comparación
 * (E-150).
 */
public final class TypeDispatch implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("TYPE_DISPATCH"),
            "El comportamiento no se elige comparando un discriminador (texto, carácter, enum, constante, bandera o etiqueta"
                    + " de un rol) contra sus casos: cada caso es un objeto que sabe lo suyo.",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-150: un value object que calcula su bandera desde un texto con una sola comparación; E-151: la bandera o el"
                    + " discriminador guardados en una local o pasados a un privado por parámetro antes de comparar.");

    private static final Set<String> FUNCTIONAL = Set.of("Function", "BiFunction", "UnaryOperator", "BinaryOperator",
            "Supplier", "Consumer", "BiConsumer", "Predicate", "BiPredicate", "Runnable", "Callable", "IntFunction",
            "ToIntFunction", "ToLongFunction", "ToDoubleFunction", "IntUnaryOperator", "IntPredicate", "BooleanSupplier",
            "IntSupplier", "DoubleUnaryOperator", "LongUnaryOperator");

    /** El texto vacío: un centinela, no un caso (D-143, provisoria). */
    private static final String EMPTY_TEXT = "\"\"";

    private static final String ROLE_FROM_CASES = "Que cada caso sea un objeto que sabe lo suyo: defineRole con el"
            + " comportamiento que hoy elige la cadena (lo que cambia de un caso a otro), un concepto por caso que lo"
            + " cumple con addImplementor, y en lugar del discriminador un colaborador del tipo del rol al que se le envía"
            + " ese mensaje. Si los casos solo difieren en un dato, que ese dato sea el valor y no una etiqueta.";
    private static final String ASK_THE_ROLE = "Que el rol haga lo que hoy decide quien pregunta (tell, don't ask): en"
            + " una clase nueva, un rol (defineRole) con el mensaje que pide ese comportamiento, que cada implementador"
            + " cumple a su manera con addImplementor, y quien ramificaba le envía ese mensaje.";
    private static final String POLYMORPHISM_DEBT = "Ya está en el dominio: replaceConditionalWithPolymorphism con class"
            + " (la clase que decide), method y discriminator (el parámetro o el campo del tipo del rol) pasa la decisión al"
            + " rol con una versión por implementador, de a un método por vez (la deuda de las otras decisiones se tolera"
            + " mientras tanto, D-118); después, removeMethod quita el mensaje que quedó sin emisores.";

    /** La severidad de {@code CODE_FACTORY} (D-159, decisión del usuario: {@code error} aunque el discriminador sea entero). */
    private static final Severity CODE_FACTORY_SEVERITY = Severity.ERROR;
    private static final String CODE_FACTORY_REQUIRED = "Que cada caso sea un objeto que sabe reconocer su código: un"
            + " rol (por ejemplo OpcodePattern) con matches(código) y un mensaje que construye el resultado; un concepto"
            + " por patrón (defineConcept y addImplementor); y un conjunto (defineConcept con una lista de patrones) que"
            + " devuelve lo que construye el primer patrón que reconoce el código. Después redefiní este método para que"
            + " le pida el resultado al conjunto (redefineMessage, intent refactor).";

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        List<DispatchShape.Test> tests = new ArrayList<>();
        for (CodeBody body : type.bodies()) {
            if (body.isValueEquality() || body.member().contains("<init")) {
                continue;
            }
            tests.addAll(DispatchShape.testsIn(body));
            violations.addAll(flagBranches(body));
            violations.addAll(implementorEqualities(body));
            violations.addAll(localFunctionMaps(body));
            violations.addAll(constructionTables(body));
        }
        Set<DispatchShape.Test> labelled = Collections.newSetFromMap(new IdentityHashMap<>());
        violations.addAll(labelComparisons(tests, labelled));
        List<DispatchShape.Test> rest = tests.stream().filter(test -> !labelled.contains(test)).toList();
        violations.addAll(chains(type, rest));
        violations.addAll(declaredFunctionMaps(type));
        return violations;
    }

    // --- DISCRIMINATOR_CHAIN ---

    /**
     * Las cadenas: las pruebas del mismo discriminador en dos o más decisiones con conjuntos de constantes distintos (la
     * misma pertenencia repetida, {@code dia == SABADO || dia == DOMINGO} en dos métodos, no es una cadena: D-142) y
     * dos o más constantes en total. El texto vacío es un centinela, no un caso (D-143, provisoria); las constantes de un
     * value object abierto no son casos.
     */
    private static List<Violation> chains(InspectedType type, List<DispatchShape.Test> tests) {
        Map<String, List<DispatchShape.Test>> byKey = new LinkedHashMap<>();
        for (DispatchShape.Test test : tests) {
            if (test.kind().isCase() && !test.constant().equals(EMPTY_TEXT)) {
                byKey.computeIfAbsent(Discriminator.key(test.subject(), test.body()), key -> new ArrayList<>()).add(test);
            }
        }
        List<Violation> violations = new ArrayList<>();
        byKey.forEach((key, group) -> {
            if (!isChain(group)) {
                return;
            }
            List<DispatchShape.Test> rest = new ArrayList<>(group);
            Map<String, List<DispatchShape.Test>> byMember = new LinkedHashMap<>();
            group.forEach(test -> byMember.computeIfAbsent(test.body().member(), member -> new ArrayList<>()).add(test));
            byMember.values().forEach(inMember -> codeFactory(inMember, constantsOf(inMember)).ifPresent(factory -> {
                violations.add(factory);
                rest.removeAll(inMember);
            }));
            if (rest.size() == group.size() || isChain(rest)) {
                violations.add(chain(type, key, rest, constantsOf(rest)));
            }
        });
        return violations;
    }

    private static boolean isChain(List<DispatchShape.Test> group) {
        Map<Node, Set<String>> decisions = new IdentityHashMap<>();
        for (DispatchShape.Test test : group) {
            decisions.computeIfAbsent(test.decision(), decision -> new TreeSet<>()).add(test.constant());
        }
        return new HashSet<>(decisions.values()).size() >= 2 && constantsOf(group).size() >= 2;
    }

    private static Set<String> constantsOf(List<DispatchShape.Test> group) {
        Set<String> constants = new LinkedHashSet<>();
        group.forEach(test -> constants.add(test.constant()));
        return constants;
    }

    private static Violation chain(InspectedType type, String key, List<DispatchShape.Test> group, Set<String> constants) {
        DispatchShape.Test first = group.getFirst();
        boolean decides = group.stream().anyMatch(test -> test.kind().decides()
                && !(test.kind() == Discriminator.Kind.TEXT && Discriminator.isOwnFactory(test.body())));
        boolean foreign = group.stream().anyMatch(test -> test.kind() == Discriminator.Kind.FOREIGN_ENUM);
        String field = key.startsWith("field:") ? key.substring(key.lastIndexOf('.') + 1) : "";
        Optional<TypeDeclaration<?>> code = field.isEmpty() ? Optional.empty() : domainTypeOf(first.body().owner(), field);
        boolean closedCode = code.isPresent() && group.stream().anyMatch(test -> test.kind() == Discriminator.Kind.ENUM
                || test.kind() == Discriminator.Kind.VALUE_CONSTANT);
        boolean withData = closedCode && code.get() instanceof EnumDeclaration enumeration
                && Discriminator.hasData(enumeration);
        boolean typeCode = closedCode && !withData;
        Set<String> members = new LinkedHashSet<>();
        group.forEach(test -> members.add(test.body().member()));
        String subject = Discriminator.root(first.subject()).toString();
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("discriminator", subject);
        evidence.put("constants", List.copyOf(constants));
        evidence.put("members", List.copyOf(members));
        Violation violation = first.body().violationAt(DESCRIPTION, first.node(), "Elige qué hacer comparando '"
                        + subject + "' contra sus casos (" + String.join(", ", constants) + ") en " + group.size()
                        + " lugares: es un despacho por tipo escrito con comparaciones. Cada caso es un valor que se"
                        + " pregunta, no un objeto con su comportamiento.")
                .withSubcode("DISCRIMINATOR_CHAIN").withEvidence(evidence)
                .requiring(ROLE_FROM_CASES)
                .requiringWhenPreexisting(debtRequired(type, field, typeCode, withData, foreign, code))
                .notValid("cambiar la cadena por ternarios, un switch o un mapa de funciones",
                        "repartir las comparaciones en métodos privados o en otra clase",
                        "cambiar el texto por un entero, un enum o un value object con constantes")
                .suggesting(typeCode ? "replaceTypeCodeWithState" : "defineRole", type.simpleName(),
                        "Un rol con lo que cambia de un caso a otro y un implementador por caso.");
        return decides ? violation : violation.withSeverity(Severity.HUMAN_REVIEW);
    }

    // --- CODE_FACTORY ---

    /**
     * D-159: la cadena (las pruebas de un mismo miembro, para que una fábrica nueva no se esconda en la deuda de otra)
     * cuyas ramas producen al menos dos implementadores distintos de un mismo rol del dominio (o
     * subclases distintas de una misma clase del dominio) es una fábrica de código, sea cual sea el discriminador. Gana
     * sobre {@code DISCRIMINATOR_CHAIN}: una sola violación, que lo nombra en {@code evidence.subsumes}.
     */
    private static Optional<Violation> codeFactory(List<DispatchShape.Test> group, Set<String> constants) {
        Map<String, Set<String>> bySupertype = new LinkedHashMap<>();
        for (DispatchShape.Test test : group) {
            CodeProduct.ofBranch(test.decision()).ifPresent(product -> product.domainSupertypes()
                    .forEach(supertype -> bySupertype.computeIfAbsent(supertype, found -> new LinkedHashSet<>())
                            .add(product.identity())));
        }
        Optional<Map.Entry<String, Set<String>>> role = bySupertype.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= 2).findFirst();
        if (role.isEmpty()) {
            return Optional.empty();
        }
        DispatchShape.Test first = group.getFirst();
        String simpleRole = simple(role.get().getKey());
        String subject = Discriminator.root(first.subject()).toString();
        Set<String> members = new LinkedHashSet<>();
        group.forEach(test -> members.add(test.body().member()));
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("discriminator", subject);
        evidence.put("constants", List.copyOf(constants));
        evidence.put("members", List.copyOf(members));
        evidence.put("role", simpleRole);
        evidence.put("products", role.get().getValue().stream().map(TypeDispatch::simple).toList());
        evidence.put("subsumes", "DISCRIMINATOR_CHAIN");
        Violation violation = first.body().violationAt(DESCRIPTION, first.node(), "Elige qué " + simpleRole
                        + " construir comparando '" + subject + "' contra sus casos (" + String.join(", ", constants)
                        + "): es una fábrica de código. Cada caso es un código que se pregunta, no un objeto que sabe"
                        + " reconocerlo.")
                .withSubcode("CODE_FACTORY").withEvidence(evidence)
                .requiring(CODE_FACTORY_REQUIRED)
                .requiringWhenPreexisting(CODE_FACTORY_REQUIRED)
                .notValid("cambiar el switch por una cadena de if, ternarios, máscaras o un mapa de constructores",
                        "pasar la construcción a un privado o a referencias a constructor (X::new)",
                        "agregar un caso más a la fábrica")
                .suggesting("defineRole", simpleRole, "Un rol de patrones con matches(código) y un mensaje que"
                        + " construye el " + simpleRole + "; un concepto por patrón y un conjunto que los recorre.");
        return Optional.of(CODE_FACTORY_SEVERITY == Severity.ERROR ? violation
                : violation.withSeverity(CODE_FACTORY_SEVERITY));
    }

    /**
     * E-176 (tramo 12d): la tabla de construcción por código, un arreglo o una lista de implementadores distintos de un
     * rol indexada por un valor ({@code tabla[codigo]}, {@code tabla.get(codigo)}). Recorrer la lista
     * ({@code patterns.stream().filter(...)}) no es indexarla. El mapa ya lo rechaza {@code MAP_BY_KEY}.
     */
    private static List<Violation> constructionTables(CodeBody body) {
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            Expression table;
            Expression index;
            if (node instanceof ArrayAccessExpr access) {
                table = access.getName();
                index = access.getIndex();
            } else if (node instanceof MethodCallExpr call && call.getNameAsString().equals("get")
                    && call.getArguments().size() == 1 && call.getScope().isPresent()) {
                table = call.getScope().get();
                index = call.getArgument(0);
            } else {
                continue;
            }
            if (Discriminator.constant(index, false, Optional.empty()).isPresent()) {
                continue;
            }
            Map<String, Set<String>> bySupertype = new LinkedHashMap<>();
            tableElements(table, body).forEach(element -> CodeProduct.ofElement(element).ifPresent(product -> product
                    .domainSupertypes().forEach(supertype -> bySupertype.computeIfAbsent(supertype,
                            found -> new LinkedHashSet<>()).add(product.identity()))));
            bySupertype.entrySet().stream().filter(entry -> entry.getValue().size() >= 2).findFirst()
                    .ifPresent(role -> {
                        Map<String, Object> evidence = new LinkedHashMap<>();
                        evidence.put("discriminator", Discriminator.root(index).toString());
                        evidence.put("table", table.toString());
                        evidence.put("role", simple(role.getKey()));
                        evidence.put("products", role.getValue().stream().map(TypeDispatch::simple).toList());
                        Violation violation = body.violationAt(DESCRIPTION, node, "Elige qué " + simple(role.getKey())
                                        + " usar indexando la tabla '" + table + "' con '" + index + "': es una fábrica"
                                        + " de código escrita como tabla.")
                                .withSubcode("CODE_FACTORY").withEvidence(evidence)
                                .requiring(CODE_FACTORY_REQUIRED).requiringWhenPreexisting(CODE_FACTORY_REQUIRED)
                                .notValid("cambiar la tabla por un switch, una cadena de if o un mapa",
                                        "indexar la tabla desde un privado")
                                .suggesting("defineRole", simple(role.getKey()), "Un rol de patrones con"
                                        + " matches(código); un concepto por patrón y un conjunto que los recorre.");
                        violations.add(CODE_FACTORY_SEVERITY == Severity.ERROR ? violation
                                : violation.withSeverity(CODE_FACTORY_SEVERITY));
                    });
        }
        return violations;
    }

    /** Los elementos de la tabla: escrita ahí mismo, o con que se inicializa un campo propio o una local. */
    private static List<Expression> tableElements(Expression table, CodeBody body) {
        Expression value = Discriminator.unwrapped(table);
        String name = value instanceof NameExpr simpleName ? simpleName.getNameAsString()
                : value instanceof FieldAccessExpr access && access.getScope().isThisExpr() ? access.getNameAsString()
                        : null;
        if (name == null) {
            return elementsOf(value);
        }
        Optional<Expression> initializer = table.findAncestor(CallableDeclaration.class)
                .flatMap(callable -> callable.findFirst(VariableDeclarator.class, local -> local.getNameAsString()
                        .equals(name)))
                .or(() -> body.owner().getFieldByName(name).map(field -> field.getVariable(0)))
                .flatMap(VariableDeclarator::getInitializer);
        return initializer.map(TypeDispatch::elementsOf).orElse(List.of());
    }

    /** Los elementos de {@code {...}}, {@code new T[] {...}}, {@code List.of(...)} o {@code Arrays.asList(...)}. */
    private static List<Expression> elementsOf(Expression written) {
        Expression init = Discriminator.unwrapped(written);
        if (init instanceof ArrayCreationExpr creation && creation.getInitializer().isPresent()) {
            return creation.getInitializer().get().getValues();
        }
        if (init instanceof ArrayInitializerExpr array) {
            return array.getValues();
        }
        if (init instanceof MethodCallExpr call && (call.getNameAsString().equals("of")
                || call.getNameAsString().equals("asList")) && call.getScope().map(Expression::toString)
                        .filter(scope -> scope.endsWith("List") || scope.endsWith("Arrays")).isPresent()) {
            return call.getArguments();
        }
        return List.of();
    }

    private static String simple(String qualified) {
        return qualified.substring(qualified.lastIndexOf('.') + 1);
    }

    /** Qué pedir cuando la cadena ya estaba en el dominio: {@code replaceTypeCodeWithState} solo si aplica (D-145). */
    private static String debtRequired(InspectedType type, String field, boolean typeCode, boolean withData,
            boolean foreign, Optional<TypeDeclaration<?>> code) {
        if (typeCode) {
            return "La cadena ya está en el dominio y '" + field + "' es un enum o un value object con constantes:"
                    + " replaceTypeCodeWithState con class " + type.simpleName() + " y field " + field + " lo reemplaza"
                    + " por un rol de estado con un implementador por constante.";
        }
        if (withData) {
            return "La cadena ya está en el dominio, pero replaceTypeCodeWithState no aplica: '" + field + "' es un enum"
                    + " con datos (" + code.map(TypeDeclaration::getNameAsString).orElse("") + ": argumentos, campos o"
                    + " constructores), no un código de tipo. " + ROLE_FROM_CASES + " Si no se puede saldar así, pedir"
                    + " revisión humana con escalate.";
        }
        if (foreign) {
            return "La cadena ya está en el dominio y compara un enum ajeno al dominio: replaceTypeCodeWithState no"
                    + " aplica. " + ROLE_FROM_CASES + " Si los casos son una regla de negocio legítima, pedir revisión"
                    + " humana con escalate.";
        }
        return ROLE_FROM_CASES + " Si el discriminador ya es del tipo de un rol, " + POLYMORPHISM_DEBT;
    }

    /** El tipo del dominio declarado por el campo, si lo es (un enum o un value object del dominio). */
    private static Optional<TypeDeclaration<?>> domainTypeOf(TypeDeclaration<?> owner, String field) {
        try {
            return owner.getFieldByName(field).map(declared -> declared.getElementType().resolve())
                    .filter(ResolvedType::isReferenceType)
                    .flatMap(resolved -> resolved.asReferenceType().getTypeDeclaration())
                    .flatMap(declaration -> declaration.toAst()).filter(TypeDeclaration.class::isInstance)
                    .map(node -> (TypeDeclaration<?>) node);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    // --- LABEL_COMPARISON ---

    private static List<Violation> labelComparisons(List<DispatchShape.Test> tests, Set<DispatchShape.Test> labelled) {
        List<Violation> violations = new ArrayList<>();
        Set<Node> reported = Collections.newSetFromMap(new IdentityHashMap<>());
        for (DispatchShape.Test test : tests) {
            if (!(Discriminator.root(test.subject()) instanceof MethodCallExpr call)) {
                continue;
            }
            Optional<RoleAnswers> answers = RoleAnswers.of(call);
            if (answers.isEmpty() || !answers.get().isLabel()) {
                continue;
            }
            labelled.add(test);
            if (reported.add(test.subject())) {
                violations.add(label(test, call, answers.get()));
            }
        }
        return violations;
    }

    private static Violation label(DispatchShape.Test test, MethodCallExpr call, RoleAnswers answers) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("role", answers.role());
        evidence.put("message", answers.selector());
        evidence.put("labels", answers.answers());
        Violation violation = test.body().violationAt(DESCRIPTION, test.node(), "Compara la etiqueta '" + call
                        + "' contra " + test.constant() + ": cada implementador de " + answers.role() + " contesta '"
                        + answers.selector() + "' con una constante distinta " + answers.answers() + ", así que la"
                        + " comparación pregunta qué clase de objeto es.")
                .withSubcode("LABEL_COMPARISON").withEvidence(evidence)
                .requiring(ASK_THE_ROLE + " " + POLYMORPHISM_DEBT.replace("Ya está en el dominio: ", "Si ya está en el"
                        + " dominio, "))
                .requiringWhenPreexisting(POLYMORPHISM_DEBT)
                .notValid("comparar la etiqueta con un switch, un ternario o un mapa",
                        "contestar la etiqueta con un cálculo que siempre da lo mismo",
                        "guardar la etiqueta en una local antes de compararla")
                .suggesting("replaceConditionalWithPolymorphism", answers.role(),
                        "Que el rol haga lo que hoy decide el que compara la etiqueta.");
        boolean blocks = answers.foldable() && test.kind().isLiteral();
        return blocks ? violation : violation.withSeverity(Severity.HUMAN_REVIEW);
    }

    // --- FLAG_BRANCH ---

    private static List<Violation> flagBranches(CodeBody body) {
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            Optional<RoleAnswers> answers = node instanceof MethodCallExpr call && DispatchShape.decidesABranch(call)
                    ? RoleAnswers.of(call)
                    : node instanceof MethodReferenceExpr reference && DispatchShape.filtersWith(reference)
                            ? RoleAnswers.of(reference) : Optional.empty();
            if (answers.isEmpty() || !answers.get().isFlag()) {
                continue;
            }
            Map<String, Object> evidence = new LinkedHashMap<>();
            evidence.put("role", answers.get().role());
            evidence.put("message", answers.get().selector());
            evidence.put("answers", answers.get().answers());
            Violation violation = body.violationAt(DESCRIPTION, node, "Ramifica según '" + node + "': todos los"
                            + " implementadores de " + answers.get().role() + " contestan '" + answers.get().selector()
                            + "' con una constante " + answers.get().answers() + ", así que la rama pregunta qué clase"
                            + " de objeto es y decide afuera.")
                    .withSubcode("FLAG_BRANCH").withEvidence(evidence)
                    .requiring(ASK_THE_ROLE + " " + POLYMORPHISM_DEBT.replace("Ya está en el dominio: ", "Si ya está en"
                            + " el dominio, "))
                    .requiringWhenPreexisting(POLYMORPHISM_DEBT)
                    .notValid("guardar la bandera en una local antes de ramificar",
                            "contestar la bandera con un cálculo que siempre da lo mismo",
                            "cambiar la bandera por una etiqueta o por instanceof",
                            "compararla con true o false, combinarla con & | ^, o usarla como filtro o cortocircuito")
                    .suggesting("replaceConditionalWithPolymorphism", answers.get().role(),
                            "Que el rol haga lo que hoy decide el que pregunta la bandera '" + answers.get().selector()
                                    + "'.");
            violations.add(answers.get().foldable() ? violation : violation.withSeverity(Severity.HUMAN_REVIEW));
        }
        return violations;
    }

    // --- IMPLEMENTOR_EQUALITY ---

    private static List<Violation> implementorEqualities(CodeBody body) {
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            if (!(node instanceof MethodCallExpr call)) {
                continue;
            }
            Optional<List<Expression>> operands = DispatchShape.operands(call).filter(pair -> call.getNameAsString()
                    .equals("equals"));
            if (operands.isEmpty()) {
                continue;
            }
            Expression one = Discriminator.unwrapped(operands.get().get(0));
            Expression other = Discriminator.unwrapped(operands.get().get(1));
            ObjectCreationExpr creation = one instanceof ObjectCreationExpr fresh ? fresh
                    : other instanceof ObjectCreationExpr fresh ? fresh : null;
            if (creation == null) {
                continue;
            }
            Expression compared = creation == one ? other : one;
            implementedRole(creation, compared).ifPresent(role -> violations.add(body.violationAt(DESCRIPTION, call,
                            "Compara un " + role + " con un " + creation.getType().getNameAsString() + " recién creado:"
                                    + " con la igualdad propia del implementador, la comparación pregunta qué clase de"
                                    + " " + role + " es.")
                    .withSubcode("IMPLEMENTOR_EQUALITY")
                    .requiring(ASK_THE_ROLE + " " + POLYMORPHISM_DEBT.replace("Ya está en el dominio: ", "Si ya está en"
                            + " el dominio, "))
                    .requiringWhenPreexisting(POLYMORPHISM_DEBT)
                    .notValid("comparar con una constante del implementador en lugar de un new",
                            "preguntar por el tipo con instanceof o getClass")
                    .suggesting("replaceConditionalWithPolymorphism", role,
                            "Que el rol haga lo que hoy decide la comparación.")));
        }
        return violations;
    }

    /** El rol del dominio que cumple la clase creada, si tiene igualdad propia y el otro lado es del tipo de ese rol. */
    private static Optional<String> implementedRole(ObjectCreationExpr creation, Expression compared) {
        try {
            TypeDeclaration<?> created = creation.getType().resolve().asReferenceType().getTypeDeclaration()
                    .flatMap(declaration -> declaration.toAst()).filter(TypeDeclaration.class::isInstance)
                    .map(node -> (TypeDeclaration<?>) node).orElse(null);
            if (created == null || !hasOwnEquality(created) || !(created instanceof NodeWithImplements<?> implementing)) {
                return Optional.empty();
            }
            ResolvedType type = new StaticType(compared).resolve();
            if (!type.isReferenceType()) {
                return Optional.empty();
            }
            String role = type.asReferenceType().getQualifiedName();
            boolean isRole = type.asReferenceType().getTypeDeclaration().filter(declaration -> declaration.isInterface()
                    && declaration.toAst().isPresent()).isPresent();
            String simple = role.substring(role.lastIndexOf('.') + 1);
            boolean implementsIt = implementing.getImplementedTypes().stream()
                    .anyMatch(found -> found.getNameAsString().equals(simple));
            return isRole && implementsIt ? Optional.of(simple) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static boolean hasOwnEquality(TypeDeclaration<?> type) {
        return type instanceof RecordDeclaration || type instanceof EnumDeclaration
                || type.getMethodsBySignature("equals", "Object").size() == 1;
    }

    // --- FUNCTION_MAP ---

    private static List<Violation> localFunctionMaps(CodeBody body) {
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            if (node instanceof VariableDeclarationExpr local && isFunctionMap(local.getElementType())) {
                violations.add(functionMap(body.violationAt(DESCRIPTION, node, "Guarda en una local un mapa de"
                        + " funciones (" + local.getElementType() + "): un switch por tipo escrito como tabla.")));
            }
        }
        return violations;
    }

    private static List<Violation> declaredFunctionMaps(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            String prefix = type.isMain(declared) ? "" : declared.getNameAsString() + ".";
            for (FieldDeclaration field : declared.getFields()) {
                if (isFunctionMap(field.getElementType())) {
                    violations.add(functionMap(type, prefix + field.getVariable(0).getNameAsString(),
                            "el campo", field.getElementType()));
                }
            }
            for (CallableDeclaration<?> callable : callables(declared)) {
                String member = prefix + (callable instanceof MethodDeclaration ? callable.getNameAsString()
                        : "<init>") + "/" + callable.getParameters().size();
                if (callable instanceof MethodDeclaration method && isFunctionMap(method.getType())) {
                    violations.add(functionMap(type, member, "el retorno de " + method.getNameAsString(),
                            method.getType()));
                }
                for (Parameter parameter : callable.getParameters()) {
                    if (isFunctionMap(parameter.getType())) {
                        violations.add(functionMap(type, member, "el parámetro " + parameter.getNameAsString(),
                                parameter.getType()));
                    }
                }
            }
        }
        return violations;
    }

    private static List<CallableDeclaration<?>> callables(TypeDeclaration<?> declared) {
        List<CallableDeclaration<?>> callables = new ArrayList<>(declared.getMethods());
        callables.addAll(declared.getConstructors());
        return callables;
    }

    private static Violation functionMap(InspectedType type, String member, String where, Type written) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("member", member);
        evidence.put("type", written.toString());
        return functionMap(type.violation(DESCRIPTION, "Declara " + where + " como un mapa de funciones (" + written
                + "): un switch por tipo escrito como tabla.").inMember(member).withEvidence(evidence));
    }

    private static Violation functionMap(Violation violation) {
        return violation.withSubcode("FUNCTION_MAP")
                .requiring(ROLE_FROM_CASES + " Cada función del mapa es la implementación de un caso.")
                .notValid("cambiar el mapa por una cadena de if, un switch o ternarios",
                        "cambiar las funciones por un rol con un solo implementador por clave")
                .suggesting("defineRole", "", "Un rol con lo que hacen las funciones y un implementador por clave.");
    }

    /** Un {@code Map} (o una de sus implementaciones) cuyos valores son una interfaz funcional del JDK. */
    private static boolean isFunctionMap(Type written) {
        if (!(written instanceof ClassOrInterfaceType map) || !map.getNameAsString().endsWith("Map")
                || map.getTypeArguments().filter(arguments -> arguments.size() == 2).isEmpty()) {
            return false;
        }
        Type value = map.getTypeArguments().get().get(1);
        return value instanceof ClassOrInterfaceType function && FUNCTIONAL.contains(function.getNameAsString())
                && function.getScope().map(scope -> scope.toString().startsWith("java.util.function")
                        || scope.toString().equals("java.lang") || scope.toString().equals("java.util.concurrent"))
                        .orElse(true);
    }
}
