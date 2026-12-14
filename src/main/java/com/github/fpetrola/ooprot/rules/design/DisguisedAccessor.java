package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.metrics.Accessor;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * {@code DISGUISED_ACCESSOR} (tramo 8b): las señales del lado del lector para las formas de leer el estado ajeno que la
 * procedencia ({@code PRECONDITION_FAILED/ACCESSOR}) no va a enumerar nunca (D-069). Heurística, siempre
 * {@code human_review}: cada forma tiene vecinos legítimos que solo una persona distingue. No duplica la precondición:
 * un método que ya es accesor no se mira.
 * <ul>
 * <li>{@code WHOLE_STATE_MAPPED} (E-091): devuelve toda una colección propia transformada elemento por elemento, sin
 *     recortarla ni filtrarla, con una función que no usa los parámetros del mensaje. Si la función solo convierte
 *     cada elemento a texto, ya es un getter (la precondición).</li>
 * <li>{@code ASKED_AND_DECIDED} (E-106, E-033, E-087): un emisor le pide a un colaborador propio que es un concepto o
 *     un rol un value object sin argumentos y le manda un mensaje al resultado ({@code cuenta.saldo().cubre(importe)}):
 *     pregunta y decide afuera en lugar de pedir el comportamiento.</li>
 * <li>{@code RAW_DERIVATION} (E-073): una operación de value object sin parámetros que devuelve el mismo tipo crudo de
 *     su único campo, calculado con ese campo y literales ({@code valor.abs()}, {@code unidades + 1 - 1}).</li>
 * <li>{@code SETTER_WITH_EFFECT} (E-100): a un campo de un concepto le llega un parámetro tal cual y además hay un
 *     efecto o una guarda real; puede ser una transición que registra o valida, o un setter con adorno.</li>
 * </ul>
 */
public final class DisguisedAccessor implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("DISGUISED_ACCESSOR"),
            "Quien necesita un dato de otro objeto le pide el comportamiento (tell, don't ask): ni la colección entera"
                    + " transformada, ni un valor pedido para decidir afuera, ni el dato crudo con un cálculo de adorno, ni"
                    + " un setter con un efecto al costado.",
            Scope.CLASS, Severity.HUMAN_REVIEW, RuleKind.HEURISTIC,
            "E-091: transformar cada elemento con una función que también usa un parámetro del mensaje; E-033: devolver"
                    + " el valor pedido sin decidir en el emisor (lo decide el que recibe).");

    private static final Set<String> COLLECTING = Set.of("toList", "collect", "toArray", "sorted");
    private static final Set<String> VIEWS = Set.of("keySet", "values", "entrySet");
    private static final Set<String> RAW_TYPES = Set.of("int", "long", "double", "float", "short", "byte", "char",
            "String", "BigDecimal", "BigInteger", "Integer", "Long", "Double", "Float", "Short", "Byte", "Character");
    private static final Set<String> TEXT_TYPES = Set.of("String", "char", "Character");
    /** Lo único que un texto puede hacer consigo mismo para ser una identidad de adorno (L-007 enmascara: es real). */
    private static final Set<String> TEXT_IDENTITIES = Set.of("toString", "trim", "strip", "intern", "concat", "replace",
            "format", "formatted", "valueOf");
    private static final Set<String> OBJECT_PROTOCOL = Set.of("hashCode", "toString", "compareTo", "equals");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            if (declared instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface()
                    || declared.isEnumDeclaration()) {
                continue;
            }
            boolean valueObject = new DeclaredStereotype(declared).stereotype() == Stereotype.VALUE_OBJECT;
            Set<String> fields = fieldsOf(declared);
            for (MethodDeclaration method : declared.getMethods()) {
                if (method.isStatic() || method.getBody().isEmpty() || new Accessor(method).isAccessor()) {
                    continue;
                }
                wholeStateMapped(type, declared, method, fields).ifPresent(violations::add);
                violations.addAll(askedAndDecided(type, declared, method, fields));
                if (valueObject) {
                    rawDerivation(type, declared, method, fields).ifPresent(violations::add);
                } else {
                    setterWithEffect(type, declared, method).ifPresent(violations::add);
                }
            }
        }
        return violations;
    }

    // --- WHOLE_STATE_MAPPED (E-091) ---

    private Optional<Violation> wholeStateMapped(InspectedType type, TypeDeclaration<?> declared, MethodDeclaration method,
            Set<String> fields) {
        if (method.getType().isVoidType()) {
            return Optional.empty();
        }
        for (ReturnStmt returned : method.getBody().get().findAll(ReturnStmt.class)) {
            if (returned.findAncestor(LambdaExpr.class).filter(method::isAncestorOf).isPresent()
                    || returned.getExpression().isEmpty()) {
                continue;
            }
            Optional<String> field = mappedCollection(returned.getExpression().get(), method, fields);
            if (field.isPresent()) {
                String member = member(method);
                return Optional.of(type.violation(DESCRIPTION, "El mensaje '" + method.getNameAsString() + "' de "
                                + declared.getNameAsString() + " devuelve toda la colección '" + field.get()
                                + "' transformada elemento por elemento: no descarta ninguno, así que quien lo llama"
                                + " recibe el estado entero con otra forma.")
                        .withSubcode("WHOLE_STATE_MAPPED").inMember(member).withSeverity(Severity.HUMAN_REVIEW)
                        .withEvidence(evidence(member, Map.of("field", field.get())))
                        .requiring("Revisar qué hace quien recibe la colección. Si la recorre para decidir o para"
                                + " calcular, pedirle a " + declared.getNameAsString() + " ese comportamiento"
                                + " (defineMessage); si los datos tienen que salir por la frontera, escalate.")
                        .notValid("devolver cada elemento convertido a texto (es un getter)",
                                "volcar los elementos en una colección que pasa quien llama"));
            }
        }
        return Optional.empty();
    }

    /** El campo cuya colección entera se transforma y se devuelve ({@code f.stream().map(...).toList()}), o vacío. */
    private static Optional<String> mappedCollection(Expression returned, MethodDeclaration method, Set<String> fields) {
        Expression current = unwrapped(returned);
        while (current instanceof MethodCallExpr call && COLLECTING.contains(call.getNameAsString())
                && call.getScope().isPresent()) {
            current = unwrapped(call.getScope().get());
        }
        if (!(current instanceof MethodCallExpr map) || !map.getNameAsString().equals("map")
                || map.getArguments().size() != 1 || map.getScope().isEmpty()
                || !(unwrapped(map.getScope().get()) instanceof MethodCallExpr stream)
                || !stream.getNameAsString().equals("stream") || !stream.getArguments().isEmpty()
                || stream.getScope().isEmpty()) {
            return Optional.empty();
        }
        Expression function = map.getArgument(0);
        if (!(function instanceof LambdaExpr || function instanceof MethodReferenceExpr) || usesParameters(function, method)) {
            return Optional.empty();
        }
        Expression collection = unwrapped(stream.getScope().get());
        if (collection instanceof MethodCallExpr view && VIEWS.contains(view.getNameAsString())
                && view.getArguments().isEmpty() && view.getScope().isPresent()) {
            collection = unwrapped(view.getScope().get());
        }
        return ownField(collection, method, fields);
    }

    // --- ASKED_AND_DECIDED (E-106) ---

    private List<Violation> askedAndDecided(InspectedType type, TypeDeclaration<?> declared, MethodDeclaration method,
            Set<String> fields) {
        List<Violation> violations = new ArrayList<>();
        Set<String> seen = new java.util.HashSet<>();
        for (MethodCallExpr decision : method.getBody().get().findAll(MethodCallExpr.class)) {
            if (decision.getScope().isEmpty() || !(unwrapped(decision.getScope().get()) instanceof MethodCallExpr asked)
                    || !asked.getArguments().isEmpty() || asked.getScope().isEmpty()) {
                continue;
            }
            Optional<String> field = ownField(unwrapped(asked.getScope().get()), method, fields);
            if (field.isEmpty() || !isReferenceObject(fieldType(declared, field.get()))
                    || !isValueObject(returnType(asked)) || !seen.add(field.get() + "." + asked.getNameAsString())) {
                continue;
            }
            String member = member(method);
            String owner = typeName(fieldType(declared, field.get()));
            violations.add(type.violation(DESCRIPTION, "El mensaje '" + method.getNameAsString() + "' de "
                            + declared.getNameAsString() + " le pide '" + asked.getNameAsString() + "()' a '" + field.get()
                            + "' y decide con la respuesta ('" + decision.getNameAsString() + "'): pregunta y decide afuera"
                            + " en lugar de pedirle el comportamiento a quien tiene el dato.")
                    .withSubcode("ASKED_AND_DECIDED").inMember(member).withSeverity(Severity.HUMAN_REVIEW)
                    .withEvidence(evidence(member, Map.of("emitter", member, "receiver", field.get(), "asked",
                            asked.getNameAsString() + "/0", "decision", decision.getNameAsString())))
                    .requiring("Mover la decisión al dueño del dato (tell, don't ask): que " + owner + " conteste un"
                            + " mensaje que haga lo que hoy decide '" + method.getNameAsString() + "' con '"
                            + asked.getNameAsString() + "()' (defineMessage, o un mensaje nuevo en el rol). Si "
                            + asked.getNameAsString() + "() es un dato que sale por la frontera, que lo confirme una"
                            + " persona.")
                    .notValid("guardar la respuesta en una variable y decidir igual",
                            "devolver la respuesta para que decida otro"));
        }
        return violations;
    }

    // --- RAW_DERIVATION (E-073) ---

    private Optional<Violation> rawDerivation(InspectedType type, TypeDeclaration<?> declared, MethodDeclaration method,
            Set<String> fields) {
        if (!method.getParameters().isEmpty() || OBJECT_PROTOCOL.contains(method.getNameAsString())
                || method.getBody().get().getStatements().size() != 1) {
            return Optional.empty();
        }
        Optional<Expression> returned = method.getBody().get().getStatement(0).toReturnStmt()
                .flatMap(ReturnStmt::getExpression);
        String returnType = method.getType().asString();
        if (returned.isEmpty() || !RAW_TYPES.contains(returnType) || unwrapped(returned.get()) instanceof NameExpr
                || returned.get().findFirst(LambdaExpr.class).isPresent()) {
            return Optional.empty();
        }
        Set<String> used = new java.util.LinkedHashSet<>();
        for (NameExpr name : returned.get().findAll(NameExpr.class)) {
            String identifier = name.getNameAsString();
            if (fields.contains(identifier)) {
                used.add(identifier);
            } else if (!Character.isUpperCase(identifier.charAt(0))) {
                return Optional.empty();
            }
        }
        for (FieldAccessExpr access : returned.get().findAll(FieldAccessExpr.class)) {
            if (access.getScope() instanceof ThisExpr) {
                used.add(access.getNameAsString());
            }
        }
        if (TEXT_TYPES.contains(returnType) && !onlyTextIdentities(returned.get())) {
            return Optional.empty();
        }
        if (used.size() != 1 || !onlyArithmeticOrCalls(returned.get())
                || !fieldTypeName(declared, used.iterator().next()).equals(returnType)) {
            return Optional.empty();
        }
        String field = used.iterator().next();
        String member = member(method);
        return Optional.of(type.violation(DESCRIPTION, "La operación '" + method.getNameAsString() + "' de "
                        + declared.getNameAsString() + " devuelve '" + field + "' como dato crudo (" + returnType
                        + "), calculado solo con ese campo y literales: quien la llama recibe el dato, no un"
                        + " comportamiento.")
                .withSubcode("RAW_DERIVATION").inMember(member).withSeverity(Severity.HUMAN_REVIEW)
                .withEvidence(evidence(member, Map.of("field", field, "returnType", returnType)))
                .requiring("Revisar qué hace quien la llama con el dato y mover esa decisión al value object (defineValueObject"
                        + " con la operación que necesita); si el cálculo es de negocio, que lo confirme una persona.")
                .notValid("devolver el campo con una identidad de adorno (abs, + 1 - 1, una copia por texto)"));
    }

    /** Solo literales, nombres, operadores, paréntesis, llamadas y {@code new}: nada de condiciones ni asignaciones. */
    private static boolean onlyArithmeticOrCalls(Expression expression) {
        return expression.findAll(Node.class, node -> node instanceof Expression
                && !(node instanceof NameExpr || node instanceof LiteralExpr || node instanceof BinaryExpr binary
                        && isArithmetic(binary.getOperator()) || node instanceof UnaryExpr || node instanceof EnclosedExpr
                        || node instanceof MethodCallExpr || node instanceof ObjectCreationExpr
                        || node instanceof FieldAccessExpr || node instanceof ThisExpr)).isEmpty()
                && expression.findAll(Node.class, node -> node instanceof BinaryExpr || node instanceof MethodCallExpr
                        || node instanceof ObjectCreationExpr || node instanceof UnaryExpr).size() > 0;
    }

    /** Un texto solo con identidades de adorno: {@code trim()}, {@code replace(x, x)}, {@code + ""}, {@code String.format("%s", t)}. */
    private static boolean onlyTextIdentities(Expression expression) {
        return expression.findAll(MethodCallExpr.class).stream().allMatch(call -> TEXT_IDENTITIES.contains(call.getNameAsString()))
                && expression.findAll(BinaryExpr.class).stream().allMatch(binary -> binary.getOperator() == BinaryExpr.Operator.PLUS
                        && (isEmptyText(binary.getLeft()) || isEmptyText(binary.getRight())));
    }

    private static boolean isEmptyText(Expression operand) {
        return operand.isStringLiteralExpr() && operand.asStringLiteralExpr().getValue().isEmpty();
    }

    private static boolean isArithmetic(BinaryExpr.Operator operator) {
        return switch (operator) {
            case PLUS, MINUS, MULTIPLY, DIVIDE, REMAINDER, BINARY_AND, BINARY_OR, XOR, LEFT_SHIFT, SIGNED_RIGHT_SHIFT,
                    UNSIGNED_RIGHT_SHIFT -> true;
            default -> false;
        };
    }

    // --- SETTER_WITH_EFFECT (E-100) ---

    private Optional<Violation> setterWithEffect(InspectedType type, TypeDeclaration<?> declared, MethodDeclaration method) {
        Set<String> taking = new Accessor(method).fieldsTakingAParameter();
        if (taking.isEmpty()) {
            return Optional.empty();
        }
        String member = member(method);
        String fields = String.join(", ", taking);
        return Optional.of(type.violation(DESCRIPTION, "El mensaje '" + method.getNameAsString() + "' de "
                        + declared.getNameAsString() + " guarda en '" + fields + "' un parámetro tal cual y además hace"
                        + " otra cosa (un efecto o una guarda): puede ser una transición que registra o valida, o un setter"
                        + " con adorno.")
                .withSubcode("SETTER_WITH_EFFECT").inMember(member).withSeverity(Severity.HUMAN_REVIEW)
                .withEvidence(evidence(member, Map.of("fields", fields)))
                .requiring("Mover la decisión al dueño del dato: que " + declared.getNameAsString() + " reciba lo que"
                        + " pasó (el evento, el pago) y calcule su estado nuevo con lo que sabe, en lugar de recibir el"
                        + " valor nuevo. Si es una transición legítima que registra o valida, que lo confirme una persona.")
                .notValid("agregar un efecto o una guarda alrededor de la asignación del parámetro"));
    }

    // --- ayudantes ---

    private static Map<String, Object> evidence(String member, Map<String, Object> extra) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("member", member);
        evidence.putAll(extra);
        return evidence;
    }

    private static String member(MethodDeclaration method) {
        return method.getNameAsString() + "/" + method.getParameters().size();
    }

    private static Expression unwrapped(Expression expression) {
        Expression current = expression;
        while (current instanceof EnclosedExpr enclosed) {
            current = enclosed.getInner();
        }
        return current;
    }

    /** El campo propio que nombra la expresión ({@code f} sin sombra de local ni parámetro, o {@code this.f}). */
    private static Optional<String> ownField(Expression expression, MethodDeclaration method, Set<String> fields) {
        if (expression instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                && fields.contains(access.getNameAsString())) {
            return Optional.of(access.getNameAsString());
        }
        if (expression instanceof NameExpr name && fields.contains(name.getNameAsString())
                && method.getParameterByName(name.getNameAsString()).isEmpty()
                && method.findAll(VariableDeclarator.class, local -> local.getNameAsString().equals(name.getNameAsString()))
                        .isEmpty()
                && name.findAncestor(LambdaExpr.class).stream().flatMap(lambda -> lambda.getParameters().stream())
                        .noneMatch(parameter -> parameter.getNameAsString().equals(name.getNameAsString()))) {
            return Optional.of(name.getNameAsString());
        }
        return Optional.empty();
    }

    private static boolean usesParameters(Expression function, MethodDeclaration method) {
        Set<String> parameters = new java.util.HashSet<>();
        method.getParameters().stream().map(Parameter::getNameAsString).forEach(parameters::add);
        return function.findAll(NameExpr.class).stream().anyMatch(name -> parameters.contains(name.getNameAsString()));
    }

    private static Set<String> fieldsOf(TypeDeclaration<?> declared) {
        Set<String> fields = new java.util.LinkedHashSet<>();
        declared.getFields().stream().filter(field -> !field.isStatic())
                .forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getNameAsString())));
        if (declared instanceof RecordDeclaration record) {
            record.getParameters().forEach(component -> fields.add(component.getNameAsString()));
        }
        return fields;
    }

    private static String fieldTypeName(TypeDeclaration<?> declared, String field) {
        Optional<String> written = declared.getFieldByName(field).map(FieldDeclaration::getVariables)
                .map(variables -> variables.get(0).getType().asString());
        if (written.isPresent()) {
            return written.get();
        }
        if (declared instanceof RecordDeclaration record) {
            return record.getParameters().stream().filter(component -> component.getNameAsString().equals(field))
                    .findFirst().map(component -> component.getType().asString()).orElse("");
        }
        return "";
    }

    private static Optional<ResolvedType> fieldType(TypeDeclaration<?> declared, String field) {
        return attempt(() -> declared.getFieldByName(field).map(found -> found.getVariable(0).getType().resolve()));
    }

    private static Optional<ResolvedType> returnType(MethodCallExpr call) {
        return attempt(() -> Optional.of(call.resolve().getReturnType()));
    }

    private static Optional<ResolvedType> attempt(java.util.function.Supplier<Optional<ResolvedType>> resolution) {
        try {
            return resolution.get();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Optional<TypeDeclaration<?>> declarationOf(Optional<ResolvedType> type) {
        if (type.isEmpty() || !type.get().isReferenceType()) {
            return Optional.empty();
        }
        try {
            return type.get().asReferenceType().getTypeDeclaration().flatMap(declaration -> declaration.toAst())
                    .filter(TypeDeclaration.class::isInstance).map(node -> (TypeDeclaration<?>) node);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Un concepto o un rol del dominio (con fuente en la foto): un objeto al que se le piden cosas. */
    private static boolean isReferenceObject(Optional<ResolvedType> type) {
        return declarationOf(type).filter(declaration -> !declaration.isEnumDeclaration()
                && new DeclaredStereotype(declaration).stereotype() != Stereotype.VALUE_OBJECT).isPresent();
    }

    /** Un value object del dominio que no es un enum: un dato con nombre. */
    private static boolean isValueObject(Optional<ResolvedType> type) {
        return declarationOf(type).filter(declaration -> !declaration.isEnumDeclaration()
                && new DeclaredStereotype(declaration).stereotype() == Stereotype.VALUE_OBJECT).isPresent();
    }

    private static String typeName(Optional<ResolvedType> type) {
        return declarationOf(type).map(TypeDeclaration::getNameAsString).orElse("el colaborador");
    }
}
