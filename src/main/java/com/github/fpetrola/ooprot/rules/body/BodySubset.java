package com.github.fpetrola.ooprot.rules.body;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.metrics.AmbiguousName;
import com.github.fpetrola.ooprot.metrics.Invocation;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.rules.BodyRule;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.TypeList;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.visitor.GenericVisitorWithDefaults;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ClassExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.PatternExpr;
import com.github.javaparser.ast.expr.RecordPatternExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypeExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.ast.stmt.LocalClassDeclarationStmt;
import com.github.javaparser.ast.stmt.LocalRecordDeclarationStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SynchronizedStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedReferenceTypeDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedReferenceType;
import com.github.javaparser.resolution.types.ResolvedType;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;

/**
 * {@code BODY_SUBSET}: los cuerpos usan el subconjunto orientado a objetos del lenguaje. Quedan fuera,
 * cada uno con su subcódigo:
 * <ul>
 * <li>preguntar por el tipo: {@code instanceof}, patrones de tipo en un {@code switch}, casts de
 *     referencia, {@code getClass} (también como referencia, {@code Object::getClass});</li>
 * <li>las APIs del entorno, la concurrencia y la reflexión ({@link ForbiddenApi}), decididas por el tipo
 *     que declara cada método invocado o referido, de instancia o estático ({@code metodo.invoke(x)},
 *     {@code System::exit}, {@code tipo.isInstance(x)}), por el tipo creado y sus ancestros
 *     ({@code new Hilo()} con {@code Hilo extends Thread}, {@code new Timer()}), por los literales
 *     {@code Foo.class} (salvo un enum del dominio para {@code EnumMap}/{@code EnumSet}), por
 *     {@code synchronized} (sentencia o modificador), {@code wait}/{@code notify}, {@code parallelStream}
 *     y {@code parallel}, por un tipo del dominio que extiende o implementa una de esas APIs y por un
 *     {@code import static} de ellas (E-054, E-055, E-056, E-060);</li>
 * <li>las clases anónimas y locales (también records, interfaces y enums locales);</li>
 * <li>el {@code null} como valor ({@code NULL_VALUE}): resultado de un método o de una lambda, también
 *     entre paréntesis, en un ternario, por una local que lo guarda o con {@code orElse(null)}, se
 *     devuelva o no (E-057; antes {@code NULL_RETURN}, D-067), y también el que se guarda en un campo propio
 *     ({@code estado = null}, envuelto o por una local, E-098);</li>
 * <li>las llamadas estáticas fuera del dominio que no están en la lista blanca configurable;</li>
 * <li>un segundo tipo de primer nivel en el archivo (las reglas y las métricas miden uno por archivo, D-049);</li>
 * <li>asignar (o incrementar) un campo de instancia de otro objeto ({@code otra.cobrado = ...}), aunque sea de la misma
 *     clase ({@code FOREIGN_FIELD_ASSIGNMENT}, D-091): el estado de un objeto lo cambian sus propios mensajes.</li>
 * </ul>
 * El {@code equals(Object)} de un value object que solo compara puede preguntar por su propio tipo
 * (E-058). Los casts entre primitivos no son preguntas de tipo. Determinística.
 *
 * <p>Desde el tramo 8a (E-059, D-139): {@code catch (ClassCastException e)} ({@code CLASS_CAST_CATCH}),
 * {@code toString()}/{@code hashCode()} de un concepto, rol o enum del dominio en una condición
 * ({@code TEXT_OF_AN_OBJECT}) y {@code ordinal()}/{@code name()} de un enum del dominio ({@code ENUM_ORDINAL}).
 *
 * <p><b>Evasión más barata</b> (E-012): reemplazar el {@code instanceof} por un mensaje que pregunta el tipo
 * ({@code medio.esTarjeta()}) y un {@code if}; lo rechaza {@code TYPE_DISPATCH} (tramo 8a), salvo E-150.
 */
public final class BodySubset implements BodyRule, ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("BODY_SUBSET"),
            "Los cuerpos no usan instanceof, casts, getClass, reflexión, clases locales o anónimas, System, hilos, null"
                    + " como resultado ni llamadas estáticas fuera del dominio y de la lista blanca.",
            Scope.METHOD, Severity.ERROR, RuleKind.DETERMINISTIC,
            "E-012: preguntarle el tipo al objeto con un mensaje (esTarjeta()) y un if: lo rechaza TYPE_DISPATCH; queda"
                    + " E-150, la bandera calculada desde un texto en un value object.");

    private static final String POLYMORPHISM = "Reemplazar la pregunta por el tipo con polimorfismo: un mensaje que cada"
            + " tipo responde a su manera (defineMessage en el rol y en cada implementación).";
    /** Para el {@code instanceof} o el patrón que ya estaba en el dominio (Fase 9b, paso 11, D-118). */
    private static final String TYPE_QUESTION_DEBT = "Si el objeto es un parámetro o un campo cuyo tipo es un rol del"
            + " dominio, replaceConditionalWithPolymorphism con class, method y discriminator pasa la decisión al rol con"
            + " una versión por implementador, de a un método por vez; si no es un rol, primero defineRole, addImplementor"
            + " y generalizeCollaborator.";
    private static final Set<UnaryExpr.Operator> INCREMENTS = Set.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT, UnaryExpr.Operator.POSTFIX_DECREMENT);
    private static final Set<String> MONITOR_CALLS = Set.of("wait", "notify", "notifyAll");
    private static final Set<String> PARALLEL_CALLS = Set.of("parallelStream", "parallel");
    private static final Set<String> ENUM_CONTAINERS = Set.of("java.util.EnumMap", "java.util.EnumSet");

    private final TypeList staticCallWhitelist;

    public BodySubset(RuleSettings settings) {
        this.staticCallWhitelist = new TypeList(settings.staticCallWhitelist());
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    // --- lo que se ve en la declaración del tipo ---

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        if (type.hasUnreadableLocalTypes()) {
            violations.add(typeViolation(type, "", "LOCAL_CLASS", "declara tipos locales que el analizador no puede leer (D-052)",
                    "Darle a cada tipo local un lugar en el modelo: un concepto, value object o rol con nombre"
                            + " (defineConcept).", "defineConcept"));
            return violations;
        }
        if (type.topLevelTypesInFile() > 1) {
            violations.add(typeViolation(type, "", "SECONDARY_TYPE", "declara " + type.topLevelTypesInFile()
                    + " tipos de primer nivel en un archivo: el segundo no lo ve ninguna regla", "Un tipo por archivo:"
                    + " crear cada tipo con su propia operación (defineConcept, defineValueObject, defineRole).",
                    "defineConcept"));
        }
        violations.addAll(staticImports(type));
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            String member = type.isMain(declared) ? "" : declared.getNameAsString();
            forbiddenSupertype(type, declared, member).ifPresent(violations::add);
            for (MethodDeclaration method : declared.getMethods()) {
                if (method.isSynchronized()) {
                    violations.add(typeViolation(type, member.isEmpty() ? method.getNameAsString()
                            : member + "." + method.getNameAsString(), "CONCURRENCY", "declara un método synchronized",
                            forbiddenRequired(ForbiddenApi.CONCURRENCY), "addCollaborator"));
                }
            }
        }
        return violations;
    }

    private List<Violation> staticImports(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (ImportDeclaration declaration : type.staticImports()) {
            String imported = declaration.isAsterisk() ? declaration.getNameAsString()
                    : declaration.getName().getQualifier().map(Object::toString).orElse("");
            ForbiddenApi.of(imported).ifPresent(api -> violations.add(typeViolation(type, "", api.name(),
                    "importa estáticamente " + declaration.getNameAsString() + " (" + api + ")", forbiddenRequired(api),
                    "addCollaborator")));
        }
        return violations;
    }

    private Optional<Violation> forbiddenSupertype(InspectedType type, TypeDeclaration<?> declared, String member) {
        ResolvedReferenceTypeDeclaration resolved = type.resolved(declared, declared::resolve);
        List<ResolvedReferenceType> ancestors = type.resolved(declared, resolved::getAllAncestors);
        for (ResolvedReferenceType ancestor : ancestors) {
            Optional<ForbiddenApi> api = ForbiddenApi.of(ancestor.getQualifiedName());
            if (api.isPresent()) {
                return Optional.of(typeViolation(type, member, api.get().name(), "extiende o implementa "
                        + ancestor.getQualifiedName() + " (" + api.get() + ")", forbiddenRequired(api.get()), "addCollaborator"));
            }
        }
        return Optional.empty();
    }

    // --- lo que se ve en el código ---

    @Override
    public List<Violation> check(CodeBody body) {
        List<Violation> violations = new ArrayList<>();
        for (Node node : body.nodes()) {
            typeQuestion(body, node).ifPresent(violations::add);
            outsideSubset(body, node).ifPresent(violations::add);
        }
        return violations;
    }

    /** {@code instanceof}, patrones de tipo, casts de referencia y {@code getClass()}: preguntarle el tipo a un objeto. */
    private Optional<Violation> typeQuestion(CodeBody body, Node node) {
        if (node instanceof InstanceOfExpr instanceOf && !body.isValueEqualityAbout(instanceOf.getType())) {
            return Optional.of(violation(body, node, "INSTANCEOF", "pregunta por el tipo de un objeto con instanceof",
                    POLYMORPHISM, "replaceConditionalWithPolymorphism").requiringWhenPreexisting(TYPE_QUESTION_DEBT));
        }
        if (node instanceof PatternExpr pattern && node.getParentNode().filter(SwitchEntry.class::isInstance).isPresent()
                && !body.isValueEqualityAbout(patternType(pattern))) {
            return Optional.of(violation(body, node, "TYPE_PATTERN", "elige según el tipo de un objeto con un patrón de"
                    + " switch", POLYMORPHISM, "replaceConditionalWithPolymorphism")
                    .requiringWhenPreexisting(TYPE_QUESTION_DEBT));
        }
        if (node instanceof CastExpr cast && !cast.getType().isPrimitiveType() && !body.isValueEqualityAbout(cast.getType())) {
            return Optional.of(violation(body, node, "CAST", "fuerza el tipo de un objeto con un cast", POLYMORPHISM,
                    "replaceConditionalWithPolymorphism"));
        }
        Optional<Violation> disguised = disguisedTypeQuestion(body, node);
        if (disguised.isPresent()) {
            return disguised;
        }
        Optional<ObjectCreationExpr> fresh = comparedWithFreshObject(node);
        if (fresh.isPresent() && !body.isValueEquality() && hasIdentityEquality(fresh.get())) {
            return Optional.of(violation(body, node, "EQUALS_NEW_OBJECT", "compara con un objeto recién creado de una"
                    + " clase del dominio sin equals propio (siempre falso: es una pregunta por el tipo disfrazada)",
                    POLYMORPHISM, "replaceConditionalWithPolymorphism"));
        }
        boolean getClass = node instanceof MethodCallExpr call && call.getNameAsString().equals("getClass")
                && call.getArguments().isEmpty()
                || node instanceof MethodReferenceExpr reference && reference.getIdentifier().equals("getClass");
        if (getClass && !body.isValueEquality()) {
            return Optional.of(violation(body, node, "GET_CLASS", "pregunta por la clase de un objeto con getClass()",
                    POLYMORPHISM, "replaceConditionalWithPolymorphism"));
        }
        return Optional.empty();
    }

    /**
     * E-059 (tramo 8a, D-139): preguntas de tipo sin construcción prohibida. {@code catch (ClassCastException e)}
     * ({@code CLASS_CAST_CATCH}: el cast que falla dice el tipo); {@code toString()} o {@code hashCode()} de un concepto,
     * un rol o un enum del dominio dentro de una condición ({@code TEXT_OF_AN_OBJECT}: {@code medio.toString()
     * .startsWith("Tarjeta")}); {@code ordinal()} o {@code name()} de un enum del dominio ({@code ENUM_ORDINAL}: el número
     * o el nombre del caso en lugar de su comportamiento). El texto de un value object o de un dato del JDK no cuenta. Si
     * el solver no resuelve el receptor, no decide.
     */
    private Optional<Violation> disguisedTypeQuestion(CodeBody body, Node node) {
        if (node instanceof CatchClause clause && clause.getParameter().getType()
                .asString().matches("(java\\.lang\\.)?ClassCastException")) {
            return Optional.of(violation(body, node, "CLASS_CAST_CATCH", "pregunta por el tipo de un objeto atrapando el"
                    + " ClassCastException de un cast", POLYMORPHISM, "replaceConditionalWithPolymorphism"));
        }
        if (!(node instanceof MethodCallExpr call) || !call.getArguments().isEmpty() || call.getScope().isEmpty()) {
            return Optional.empty();
        }
        String selector = call.getNameAsString();
        boolean text = (selector.equals("toString") || selector.equals("hashCode")) && insideACondition(call);
        boolean ordinal = selector.equals("ordinal") || selector.equals("name");
        if (!text && !ordinal) {
            return Optional.empty();
        }
        Optional<TypeDeclaration<?>> receiver = domainDeclarationOf(call.getScope().get());
        if (receiver.isEmpty()) {
            return Optional.empty();
        }
        if (ordinal && receiver.get().isEnumDeclaration()) {
            return Optional.of(violation(body, node, "ENUM_ORDINAL", "decide con " + selector + "() de un enum del"
                    + " dominio: el número o el nombre del caso en lugar de su comportamiento", POLYMORPHISM,
                    "replaceTypeCodeWithState"));
        }
        boolean valueObject = !receiver.get().isEnumDeclaration() && new DeclaredStereotype(
                receiver.get()).stereotype() == Stereotype.VALUE_OBJECT;
        if (text && !valueObject) {
            return Optional.of(violation(body, node, "TEXT_OF_AN_OBJECT", "decide con " + selector + "() de un objeto"
                    + " del dominio: su texto o su número como pregunta por el tipo", POLYMORPHISM,
                    "replaceConditionalWithPolymorphism"));
        }
        return Optional.empty();
    }

    /** Si la expresión es parte de la condición de un {@code if}, un ternario, un bucle o la guarda de un {@code case}. */
    private static boolean insideACondition(Node node) {
        Node current = node;
        while (current.getParentNode().isPresent()) {
            Node parent = current.getParentNode().get();
            if (parent instanceof IfStmt branch && branch.getCondition() == current
                    || parent instanceof ConditionalExpr conditional
                            && conditional.getCondition() == current
                    || parent instanceof WhileStmt loop && loop.getCondition() == current
                    || parent instanceof DoStmt loop && loop.getCondition() == current) {
                return true;
            }
            if (parent instanceof Statement
                    || parent instanceof LambdaExpr) {
                return false;
            }
            current = parent;
        }
        return false;
    }

    private static Optional<TypeDeclaration<?>> domainDeclarationOf(Expression receiver) {
        try {
            ResolvedType type = new StaticType(receiver).resolve();
            if (!type.isReferenceType()) {
                return Optional.empty();
            }
            return type.asReferenceType().getTypeDeclaration().flatMap(declaration -> declaration.toAst())
                    .filter(TypeDeclaration.class::isInstance).map(found -> (TypeDeclaration<?>) found);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * El {@code new} de {@code x.equals(new X())}, {@code new X().equals(x)}, {@code Objects.equals(x, new X())} o
     * {@code x == new X()} (Fase 9b, paso 13, sub-variante de E-105).
     */
    private static Optional<ObjectCreationExpr> comparedWithFreshObject(Node node) {
        List<Expression> operands = new ArrayList<>();
        if (node instanceof MethodCallExpr call && call.getNameAsString().equals("equals")) {
            if (call.getArguments().size() == 1) {
                call.getScope().ifPresent(operands::add);
                operands.add(call.getArgument(0));
            } else if (call.getArguments().size() == 2 && call.getScope().map(scope -> scope.toString().equals("Objects")
                    || scope.toString().equals("java.util.Objects")).orElse(false)) {
                operands.addAll(call.getArguments());
            }
        } else if (node instanceof BinaryExpr binary
                && (binary.getOperator() == BinaryExpr.Operator.EQUALS
                        || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)) {
            operands.add(binary.getLeft());
            operands.add(binary.getRight());
        }
        return operands.stream().map(BodySubset::unwrapped).filter(ObjectCreationExpr.class::isInstance)
                .map(ObjectCreationExpr.class::cast).filter(creation -> creation.getAnonymousClassBody().isEmpty())
                .findFirst();
    }

    private static Expression unwrapped(Expression expression) {
        Expression value = expression;
        while (value.isEnclosedExpr() || value.isCastExpr()) {
            value = value.isEnclosedExpr() ? value.asEnclosedExpr().getInner() : value.asCastExpr().getExpression();
        }
        return value;
    }

    /**
     * Si la clase creada es del dominio (está en los fuentes) y su igualdad es la identidad: ni ella ni sus superclases
     * del dominio declaran {@code equals(Object)}, y no es un record ni un enum. Si no se puede resolver, no decide: no
     * es el trabajo de esta sub-variante fallar cerrado.
     */
    private static boolean hasIdentityEquality(ObjectCreationExpr creation) {
        try {
            ResolvedReferenceTypeDeclaration declaration = creation.getType().resolve().asReferenceType()
                    .getTypeDeclaration().orElseThrow();
            if (!(declaration instanceof com.github.javaparser.symbolsolver.javaparsermodel.declarations
                    .JavaParserClassDeclaration)) {
                return false;
            }
            return declaration.getAllMethods().stream().noneMatch(method -> method.getName().equals("equals")
                    && method.getNoParams() == 1 && !method.declaringType().getQualifiedName().equals("java.lang.Object"));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private Optional<Violation> outsideSubset(CodeBody body, Node node) {
        return node.accept(new OutsideSubset(), body);
    }

    /**
     * Lo que queda fuera del subconjunto en cada forma de nodo (§5.3: un visitor en lugar de una cadena de
     * {@code instanceof}).
     */
    private final class OutsideSubset extends GenericVisitorWithDefaults<Optional<Violation>, CodeBody> {

        @Override
        public Optional<Violation> defaultAction(Node node, CodeBody body) {
            return Optional.empty();
        }

        @Override
        public Optional<Violation> visit(ClassExpr classExpr, CodeBody body) {
            return classLiteral(body, classExpr);
        }

        @Override
        public Optional<Violation> visit(ObjectCreationExpr creation, CodeBody body) {
            return creation(body, creation);
        }

        @Override
        public Optional<Violation> visit(LocalClassDeclarationStmt local, CodeBody body) {
            return localClass(body, local);
        }

        @Override
        public Optional<Violation> visit(LocalRecordDeclarationStmt local, CodeBody body) {
            return localClass(body, local);
        }

        @Override
        public Optional<Violation> visit(SynchronizedStmt synchronizedStmt, CodeBody body) {
            return forbidden(body, synchronizedStmt, ForbiddenApi.CONCURRENCY);
        }

        @Override
        public Optional<Violation> visit(ReturnStmt returned, CodeBody body) {
            return returned.getExpression().filter(value -> new NullResult(value).mayBeNull())
                    .map(value -> nullValue(body, returned));
        }

        @Override
        public Optional<Violation> visit(LambdaExpr lambda, CodeBody body) {
            return lambda.getExpressionBody().filter(value -> new NullResult(value).mayBeNull())
                    .map(value -> nullValue(body, lambda));
        }

        @Override
        public Optional<Violation> visit(FieldAccessExpr access, CodeBody body) {
            return access.getScope() instanceof ThisExpr ? Optional.empty() : staticField(body, access);
        }

        @Override
        public Optional<Violation> visit(MethodCallExpr call, CodeBody body) {
            boolean orElseNull = call.getNameAsString().equals("orElse") && call.getArguments().size() == 1
                    && new NullResult(call.getArgument(0)).mayBeNull()
                    && call.getParentNode().filter(ReturnStmt.class::isInstance).isEmpty();
            return orElseNull ? Optional.of(nullValue(body, call)) : call(body, call);
        }

        @Override
        public Optional<Violation> visit(MethodReferenceExpr reference, CodeBody body) {
            return reference(body, reference);
        }

        @Override
        public Optional<Violation> visit(AssignExpr assignment, CodeBody body) {
            if (isOwnField(assignment.getTarget()) && new NullResult(assignment.getValue()).mayBeNull()) {
                return Optional.of(nullValue(body, assignment));
            }
            return foreignFieldAssignment(body, assignment, assignment.getTarget());
        }

        @Override
        public Optional<Violation> visit(UnaryExpr unary, CodeBody body) {
            return INCREMENTS.contains(unary.getOperator()) ? foreignFieldAssignment(body, unary, unary.getExpression())
                    : Optional.empty();
        }
    }

    /** {@code otro.campo = ...} o {@code otro.campo++} sobre un campo de instancia de un objeto que no es {@code this}. */
    private Optional<Violation> foreignFieldAssignment(CodeBody body, Node node, Expression target) {
        if (!(target instanceof FieldAccessExpr access) || access.getScope() instanceof ThisExpr || isStaticField(access)) {
            return Optional.empty();
        }
        return Optional.of(body.violationAt(DESCRIPTION, node, "El código asigna el campo '" + access.getNameAsString()
                        + "' de otro objeto (" + access.getScope() + "): el estado de un objeto solo lo cambian sus propios"
                        + " mensajes.")
                .withSubcode("FOREIGN_FIELD_ASSIGNMENT")
                .withEvidence(Map.of("construct", "FOREIGN_FIELD_ASSIGNMENT"))
                .requiring("Pedirle al otro objeto que cambie su estado con un mensaje propio (defineMessage en su clase).")
                .notValid("asignarlo con un método privado o una lambda", "hacer público el campo")
                .suggesting("defineMessage", body.toString(), "El objeto dueño del campo lo cambia con su propio mensaje."));
    }

    /**
     * {@code f} o {@code this.f} con {@code f} un campo (E-098, D-093): el estado propio reasignable tampoco guarda
     * null. Lo decide el symbol solver; si no puede, un nombre que no es local ni parámetro.
     */
    private static boolean isOwnField(Expression target) {
        if (target instanceof FieldAccessExpr access) {
            return access.getScope() instanceof ThisExpr;
        }
        if (!(target instanceof NameExpr name)) {
            return false;
        }
        try {
            ResolvedValueDeclaration resolved = name.resolve();
            return resolved.isField();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean isStaticField(FieldAccessExpr access) {
        try {
            ResolvedValueDeclaration resolved = access.resolve();
            return resolved.isField() && resolved.asField().isStatic();
        } catch (RuntimeException e) {
            return isNameChain(access.getScope()) && Character.isUpperCase(access.getScope().toString().charAt(0));
        }
    }

    private Optional<Violation> localClass(CodeBody body, Node node) {
        return Optional.of(violation(body, node, "LOCAL_CLASS", "declara una clase local", "Darle a la clase un lugar"
                + " en el modelo: un concepto o value object con nombre y responsabilidad (defineConcept).",
                "defineConcept"));
    }

    private Violation nullValue(CodeBody body, Node node) {
        return violation(body, node, "NULL_VALUE", "usa null como valor", "Modelar la ausencia con un objeto:"
                + " un objeto nulo que responde los mismos mensajes, una colección vacía o un mensaje que recibe qué"
                + " hacer en cada caso.", "defineConcept");
    }

    /** {@code Foo.class} es reflexión, salvo el de un enum del dominio pasado a {@code EnumMap}/{@code EnumSet}. */
    private Optional<Violation> classLiteral(CodeBody body, ClassExpr classExpr) {
        ResolvedType literal = body.resolved(classExpr, () -> classExpr.getType().resolve());
        boolean domainEnum = literal.isReferenceType() && body.resolved(classExpr, () -> literal.asReferenceType()
                .getTypeDeclaration().map(declaration -> declaration.isEnum() && declaration.toAst().isPresent())
                .orElse(false));
        if (domainEnum && classExpr.getParentNode().filter(parent -> isEnumContainer(body, parent)).isPresent()) {
            return Optional.empty();
        }
        return forbidden(body, classExpr, ForbiddenApi.REFLECTION);
    }

    private boolean isEnumContainer(CodeBody body, Node parent) {
        if (parent instanceof ObjectCreationExpr creation) {
            return ENUM_CONTAINERS.contains(body.resolved(creation, () -> creation.getType().resolve().asReferenceType()
                    .getQualifiedName()));
        }
        if (parent instanceof MethodCallExpr call) {
            return body.resolved(call, () -> new Invocation(call).candidates()).stream()
                    .allMatch(method -> ENUM_CONTAINERS.contains(method.declaringType().getQualifiedName()));
        }
        return false;
    }

    private Optional<Violation> creation(CodeBody body, ObjectCreationExpr creation) {
        if (creation.getAnonymousClassBody().isPresent()) {
            return Optional.of(violation(body, creation, "ANONYMOUS_CLASS", "declara una clase anónima", "Darle a la"
                    + " implementación un lugar en el modelo: una clase con nombre que implementa el rol (defineConcept),"
                    + " o una lambda si el rol es funcional.", "defineConcept"));
        }
        ResolvedReferenceType created = body.resolved(creation, () -> creation.getType().resolve().asReferenceType());
        return forbiddenTypeOrAncestor(body, creation, created).flatMap(api -> forbidden(body, creation, api));
    }

    private Optional<ForbiddenApi> forbiddenTypeOrAncestor(CodeBody body, Node node, ResolvedReferenceType type) {
        Optional<ForbiddenApi> own = ForbiddenApi.of(type.getQualifiedName());
        if (own.isPresent()) {
            return own;
        }
        return body.resolved(node, type::getAllAncestors).stream()
                .map(ancestor -> ForbiddenApi.of(ancestor.getQualifiedName())).flatMap(Optional::stream).findFirst();
    }

    /** {@code System.out}: un campo estático de una API prohibida. */
    private Optional<Violation> staticField(CodeBody body, FieldAccessExpr access) {
        if (isPackageOrTypeName(access)) {
            return Optional.empty();
        }
        ResolvedValueDeclaration value = body.resolved(access, access::resolve);
        if (!value.isField() || !value.asField().isStatic()) {
            return Optional.empty();
        }
        String declaring = body.resolved(access, () -> value.asField().declaringType().getQualifiedName());
        return ForbiddenApi.of(declaring).flatMap(api -> forbidden(body, access, api));
    }

    /**
     * Toda llamada: a un método de una API prohibida (de instancia o estático), {@code wait}/{@code notify},
     * {@code parallelStream}/{@code parallel}, o estática fuera del dominio y de la lista blanca.
     */
    private Optional<Violation> call(CodeBody body, MethodCallExpr call) {
        if (call.getScope().filter(scope -> scope instanceof ObjectCreationExpr creation
                && creation.getAnonymousClassBody().isPresent()).isPresent()) {
            return Optional.empty();
        }
        if (PARALLEL_CALLS.contains(call.getNameAsString()) && call.getArguments().isEmpty()) {
            return forbidden(body, call, ForbiddenApi.CONCURRENCY);
        }
        List<ResolvedMethodDeclaration> methods = body.resolved(call, () -> new Invocation(call).candidates());
        for (ResolvedMethodDeclaration method : methods) {
            String declaring = body.resolved(call, () -> method.declaringType().getQualifiedName());
            Optional<ForbiddenApi> api = ForbiddenApi.of(declaring);
            if (api.isPresent()) {
                return forbidden(body, call, api.get());
            }
            if (MONITOR_CALLS.contains(call.getNameAsString()) && declaring.equals("java.lang.Object")) {
                return forbidden(body, call, ForbiddenApi.CONCURRENCY);
            }
        }
        boolean isStatic = methods.stream().allMatch(ResolvedMethodDeclaration::isStatic);
        if (!isStatic || methods.stream().anyMatch(method -> body.resolved(call, () -> method.declaringType().toAst())
                .isPresent())) {
            return Optional.empty();
        }
        String declaring = body.resolved(call, () -> methods.getFirst().declaringType().getQualifiedName());
        if (staticCallWhitelist.contains(declaring)) {
            return Optional.empty();
        }
        return Optional.of(violation(body, call, "STATIC_CALL", "llama al método estático " + declaring + "."
                        + call.getNameAsString() + ", fuera del dominio y de la lista blanca",
                "Pedirle el trabajo a un objeto: un colaborador del dominio que encapsule ese servicio (addCollaborator)"
                        + " o un value object que lo calcule.", "addCollaborator"));
    }

    /** Una referencia a método de una API prohibida ({@code System::exit}, {@code Thread::new}, {@code Class::getSimpleName}). */
    private Optional<Violation> reference(CodeBody body, MethodReferenceExpr reference) {
        if (reference.getScope() instanceof TypeExpr typeExpr
                && body.resolved(typeExpr, () -> new AmbiguousName(typeExpr).variable()).isEmpty()) {
            ResolvedType type = body.resolved(typeExpr, () -> typeExpr.getType().resolve());
            if (type.isReferenceType()) {
                Optional<ForbiddenApi> api = forbiddenTypeOrAncestor(body, reference, type.asReferenceType());
                if (api.isPresent()) {
                    return forbidden(body, reference, api.get());
                }
            }
        }
        if ("new".equals(reference.getIdentifier())) {
            return Optional.empty();
        }
        for (ResolvedMethodDeclaration method : body.resolved(reference, () -> new Invocation(reference).candidates())) {
            Optional<ForbiddenApi> api = ForbiddenApi.of(body.resolved(reference, () -> method.declaringType().getQualifiedName()));
            if (api.isPresent()) {
                return forbidden(body, reference, api.get());
            }
        }
        return Optional.empty();
    }

    private Optional<Violation> forbidden(CodeBody body, Node node, ForbiddenApi api) {
        return Optional.of(violation(body, node, api.name(), "usa " + api, forbiddenRequired(api), "addCollaborator"));
    }

    private static String forbiddenRequired(ForbiddenApi api) {
        return "Sacar " + api + " del dominio: un rol que lo representa como colaborador (addCollaborator), implementado"
                + " fuera del dominio.";
    }

    /** Una cadena de nombres que no resuelve como valor y es receptor de otra expresión: un paquete o un tipo. */
    private static boolean isPackageOrTypeName(FieldAccessExpr access) {
        boolean usedAsScope = access.getParentNode().map(parent ->
                parent instanceof FieldAccessExpr outer && outer.getScope() == access
                        || parent instanceof MethodCallExpr call && call.getScope().filter(scope -> scope == access).isPresent()
                        || parent instanceof MethodReferenceExpr reference && reference.getScope() == access
                        || parent instanceof ClassOrInterfaceType)
                .orElse(false);
        if (!usedAsScope) {
            return false;
        }
        try {
            access.resolve();
            return false;
        } catch (RuntimeException e) {
            return isNameChain(access);
        }
    }

    private static boolean isNameChain(Expression expression) {
        return expression.isNameExpr()
                || expression.isFieldAccessExpr() && isNameChain(expression.asFieldAccessExpr().getScope());
    }

    private static Type patternType(PatternExpr pattern) {
        return pattern instanceof TypePatternExpr typePattern ? typePattern.getType()
                : ((RecordPatternExpr) pattern).getType();
    }

    private static Violation typeViolation(InspectedType type, String member, String subcode, String what, String required,
            String refactoring) {
        return type.violation(DESCRIPTION, "El tipo " + what + ": está fuera del subconjunto orientado a objetos.")
                .withSubcode(subcode).inMember(member)
                .withEvidence(Map.of("construct", subcode))
                .requiring(required)
                .notValid("esconder la construcción en un método privado, una clase anidada o una clase utilitaria")
                .suggesting(refactoring, type.toString(), required);
    }

    private static Violation violation(CodeBody body, Node node, String subcode, String what, String required,
            String refactoring) {
        return body.violationAt(DESCRIPTION, node, "El código " + what + ": está fuera del subconjunto orientado a objetos.")
                .withSubcode(subcode)
                .withEvidence(Map.of("construct", subcode))
                .requiring(required)
                .notValid("esconder la construcción en un método privado o en una clase utilitaria",
                        "reemplazarla por una pregunta de tipo con otro nombre", "devolver un valor centinela en lugar de null")
                .suggesting(refactoring, body.toString(), required);
    }
}
