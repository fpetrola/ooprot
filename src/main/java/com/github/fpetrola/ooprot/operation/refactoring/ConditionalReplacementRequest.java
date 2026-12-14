package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.polymorphism.RoleContract;
import com.github.fpetrola.ooprot.operation.refactoring.cases.CaseMark;
import com.github.fpetrola.ooprot.operation.refactoring.cases.CaseSpecializer;
import com.github.fpetrola.ooprot.operation.refactoring.cases.EnumCases;
import com.github.fpetrola.ooprot.operation.refactoring.cases.ImplementorCases;
import com.github.fpetrola.ooprot.operation.refactoring.cases.OrdinalCases;
import com.github.fpetrola.ooprot.operation.refactoring.cases.Residue;
import com.github.fpetrola.ooprot.operation.refactoring.cases.TranslatableShape;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.rules.structure.TypeCodeShape;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.PatternExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.LocalClassDeclarationStmt;
import com.github.javaparser.ast.stmt.SwitchEntry;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import java.util.TreeMap;
import java.util.Locale;
import com.github.javaparser.ast.type.ReferenceType;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.CompilationUnit;
import com.github.fpetrola.ooprot.operation.modeling.GeneratedCode;

/**
 * Lo que pidió el agente con {@code replaceConditionalWithPolymorphism} (Fase 9b, paso 11, D-117): la clase, el método
 * con el condicional, el discriminador (un parámetro del método o un campo de la clase) y, opcionales, el rol, el
 * selector del mensaje nuevo y la responsabilidad. Hacia un rol existente: el tipo declarado del discriminador es un rol
 * del dominio y sus implementadores son los casos. El método entero se especializa por caso con el mismo mecanismo de
 * {@code replaceTypeCodeWithState} (D-107); cada versión pasa a ser la implementación del mensaje nuevo en su
 * implementador, con el discriminador reemplazado por {@code this} (el mismo objeto), y el método queda delegando. Lo
 * que no se puede trasladar sin cambiar el comportamiento es {@code PRECONDITION_FAILED}, con todos los impedimentos
 * juntos, y no se escribe nada (falla cerrado).
 */
final class ConditionalReplacementRequest {

    private static final String NO_FIELD = "$sin-campo";
    /**
     * La deuda que este refactoring salda de a un método por vez: no bloquea en las clases que toca (D-118; extendida en
     * el tramo 8a a las tres formas de {@code TYPE_DISPATCH} que traslada, decisión del usuario).
     */
    private static final Set<String> TYPE_QUESTIONS = Set.of("BODY_SUBSET/INSTANCEOF", "BODY_SUBSET/TYPE_PATTERN",
            "TYPE_DISPATCH/FLAG_BRANCH", "TYPE_DISPATCH/LABEL_COMPARISON", "TYPE_DISPATCH/DISCRIMINATOR_CHAIN");
    private static final Set<String> OBJECT_PROTOCOL = Set.of("equals/java.lang.Object", "equals/Object", "hashCode/",
            "toString/");

    private final ClassName owner;
    private final String selector;
    private final Optional<Integer> arity;
    private final String discriminator;
    private final Optional<ClassName> roleName;
    private final Optional<String> newSelector;
    private final Optional<ParsedResponsibility> responsibility;

    private ConditionalReplacementRequest(ClassName owner, String selector, Optional<Integer> arity, String discriminator,
            Optional<ClassName> roleName, Optional<String> newSelector, Optional<ParsedResponsibility> responsibility) {
        this.owner = owner;
        this.selector = selector;
        this.arity = arity;
        this.discriminator = discriminator;
        this.roleName = roleName;
        this.newSelector = newSelector;
        this.responsibility = responsibility;
    }

    static ConditionalReplacementRequest from(OperationRequest request, SnippetParser parser) {
        String method = request.requiredText("method");
        Optional<Integer> arity = Optional.empty();
        String name = method;
        if (method.matches(".+/[0-9]+")) {
            name = method.substring(0, method.lastIndexOf('/'));
            arity = Optional.of(Integer.parseInt(method.substring(method.lastIndexOf('/') + 1)));
        }
        return new ConditionalReplacementRequest(parser.className("class", request.requiredText("class")),
                parser.selector("method", name).toString(), arity,
                parser.variableName("discriminator", request.requiredText("discriminator")).toString(),
                request.text("roleName").map(text -> parser.className("roleName", text)),
                request.text("selector").map(text -> parser.selector("selector", text).toString()),
                request.text("responsibility").map(text -> parser.responsibility("responsibility", text)));
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return analyze(snapshot).changes(snapshot);
    }

    /** El plan, o {@link RejectedException} con todos los impedimentos. */
    Plan analyze(DomainSnapshot snapshot) {
        TypeDeclaration<?> ownerType = ownerType(snapshot);
        MethodDeclaration method = method(ownerType);
        Optional<Parameter> parameter = method.getParameters().stream()
                .filter(found -> found.getNameAsString().equals(discriminator)).findFirst();
        Optional<VariableDeclarator> field = parameter.isPresent() ? Optional.empty() : instanceField(ownerType, discriminator);
        if (parameter.isEmpty() && field.isEmpty()) {
            throw precondition("DISCRIMINATOR_NOT_FOUND", owner + "." + selector + " no tiene un parámetro '" + discriminator
                    + "' y " + owner + " no tiene un campo de instancia con ese nombre.", Map.of("class", owner.toString(),
                    "method", selector, "discriminator", discriminator),
                    "Corregir discriminator: el parámetro del método o el campo de la clase por cuyo tipo se decide.");
        }
        Type type = parameter.map(Parameter::getType).orElseGet(() -> field.get().getType());
        ClassName role = role(snapshot, type, parameter.map(Parameter::isVarArgs).orElse(false));
        TypeDeclaration<?> roleType = snapshot.inspect(role, declared -> declared).orElseThrow();
        Map<String, TypeDeclaration<?>> implementors = implementors(snapshot, role, ownerType);

        List<Rejection> rejections = new ArrayList<>();
        String message = newSelector.orElse(selector);
        Set<String> roleSelectors = new LinkedHashSet<>();
        roleType.getMethods().stream().filter(found -> !found.isStatic())
                .forEach(found -> roleSelectors.add(found.getNameAsString() + "/" + found.getParameters().size()));
        List<String> collisions = new ArrayList<>();
        if (roleType.getMethodsByName(message).stream().anyMatch(found -> !found.isStatic())) {
            collisions.add(role.toString());
        }
        implementors.forEach((name, implementor) -> {
            if (!implementor.getMethodsByName(message).isEmpty()) {
                collisions.add(name);
            }
        });
        if (!collisions.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El mensaje '" + message + "' ya existe en "
                            + String.join(", ", collisions) + ": un rol no sobrecarga (D-094).")
                    .withSubcode("SELECTOR_COLLISION")
                    .withEvidence(Map.of("selector", message, "classes", collisions))
                    .requiring("Reenviar con selector: otro nombre para el mensaje nuevo del rol."));
        }

        BlockStmt prepared = method.getBody().orElseThrow().clone();
        Set<String> ownerNames = namesSeenBy(snapshot, ownerType);
        Set<String> ownerNested = nestedTypes(snapshot, ownerType);
        Residue residue = new Residue();
        boolean typeTests = prepare(prepared, implementors.keySet(), role.toString(), field.isPresent(),
                ownerNames, residue);
        Set<String> shadowed = new HashSet<>();
        if (field.isPresent() && declares(method, prepared, discriminator)) {
            shadowed.add(discriminator);
            residue.add("UNFOLDABLE_TEST", where(), "", discriminator, "una variable local se llama como el campo"
                    + " discriminador");
        }
        if (!method.getTypeParameters().isEmpty()) {
            residue.add("UNFOLDABLE_TEST", where(), "", method.getTypeParameters().toString(), "el método es genérico");
        }
        ImplementorCases cases = new ImplementorCases(role.toString(), implementors, domainTypes(snapshot, false),
                domainTypes(snapshot, true), discriminator, field.isPresent(), roleSelectors,
                roleType instanceof ClassOrInterfaceDeclaration declaration && declaration.getExtendedTypes().isEmpty());
        Set<String> folded = new LinkedHashSet<>();
        Map<String, BlockStmt> bodies = new LinkedHashMap<>();
        for (String implementor : implementors.keySet()) {
            BlockStmt body = new CaseSpecializer(cases.forCase(implementor, shadowed, folded)).specialize(prepared);
            leftovers(body, implementor, residue);
            overloads(body, implementor, implementors.get(implementor), roleType, snapshot, role, residue);
            captures(body, implementor, implementors.get(implementor), ownerType, method, ownerNames, ownerNested,
                    namesSeenBy(snapshot, implementors.get(implementor)), nestedTypes(snapshot, implementors.get(implementor)),
                    residue);
            bodies.put(implementor, body);
        }
        if (!typeTests && folded.isEmpty()) {
            Optional<MethodCallExpr> label = constantLabel(prepared, field.isPresent(), implementors);
            if (label.isPresent()) {
                throw precondition("UNFOLDABLE_TEST", owner + "." + selector + " decide con '" + label.get()
                                + "', que cada implementador contesta con una constante de un value object (E-113): decidir"
                                + " si dos constantes son iguales pide evaluar su igualdad, y no se traslada.",
                        Map.of("class", owner.toString(), "method", selector, "expression", label.get().toString()),
                        requiredFor("UNFOLDABLE_TEST"));
            }
            throw precondition("NO_TYPE_CONDITIONAL", owner + "." + selector + " no pregunta por el tipo de '"
                    + discriminator + "': no hay instanceof, switch por patrón ni bandera de tipo plegable sobre él.",
                    Map.of("class", owner.toString(), "method", selector, "discriminator", discriminator),
                    "Elegir el método que decide según el tipo del discriminador, o pedir el comportamiento al rol con"
                            + " defineMessage en cada implementador.");
        }
        Set<String> ownerFields = new LinkedHashSet<>();
        Map<String, FieldDeclaration> fieldDeclarations = new LinkedHashMap<>();
        ownerType.getFields().stream().filter(found -> !found.isStatic()).forEach(found -> found.getVariables()
                .forEach(variable -> {
                    ownerFields.add(variable.getNameAsString());
                    fieldDeclarations.put(variable.getNameAsString(), found);
                }));
        assignsDiscriminator(method, field.isPresent(), residue);
        nullChecks(method, field.isPresent(), residue);
        if (field.isPresent() && !ownerType.getFieldByName(discriminator).map(FieldDeclaration::isFinal).orElse(false)) {
            readAfterASend(method, residue);
        }
        TranslatableShape shape = TranslatableShape.of(method, owner.toString(), bodies,
                field.isPresent() ? discriminator : NO_FIELD, ownerFields, residue);
        if (residue.isEmpty() && shape.isTransition()) {
            residue.add("OWNER_STATE_IN_BRANCH", where(), "", discriminator, "el método cambia un campo del dueño: solo se"
                    + " traslada la forma de valor");
        }
        if (residue.isEmpty()) {
            shape.fieldsRead().stream().filter(read -> !fieldDeclarations.get(read).isFinal())
                    .forEach(read -> residue.add("OWNER_STATE_IN_BRANCH", where(), "", read, "lee un campo reasignable del"
                            + " dueño: el implementador recibiría el valor del principio del método"));
        }
        rejections.addAll(residue.asRejections(ConditionalReplacementRequest::requiredFor));
        if (!rejections.isEmpty()) {
            throw new RejectedException(rejections);
        }
        Plan plan = new Plan(role, message, method, parameter.isPresent(), shape, implementors.keySet(), ownerType,
                folded);
        List<Rejection> contract = plan.verify(snapshot);
        if (!contract.isEmpty()) {
            throw new RejectedException(contract);
        }
        return plan;
    }

    private String where() {
        return owner + "." + selector;
    }

    // ---- Forma ----

    private TypeDeclaration<?> ownerType(DomainSnapshot snapshot) {
        Optional<TypeDeclaration<?>> found = snapshot.inspect(owner, declared -> declared);
        if (found.isEmpty()) {
            throw precondition("CLASS_NOT_FOUND", "La clase " + owner + " no está en el dominio.",
                    Map.of("class", owner.toString()), "Corregir class: la clase que tiene el condicional.");
        }
        if (!(found.get() instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()) {
            throw precondition("NOT_A_CLASS", owner + " no es una clase.", Map.of("class", owner.toString()),
                    "Corregir class: la clase que tiene el condicional.");
        }
        return found.get();
    }

    private MethodDeclaration method(TypeDeclaration<?> ownerType) {
        List<MethodDeclaration> found = ownerType.getMethodsByName(selector).stream()
                .filter(candidate -> !candidate.isStatic() && candidate.getBody().isPresent())
                .filter(candidate -> arity.map(count -> candidate.getParameters().size() == count).orElse(true))
                .toList();
        if (found.isEmpty()) {
            throw precondition("METHOD_NOT_FOUND", owner + " no tiene un método de instancia '" + selector
                    + arity.map(count -> "/" + count).orElse("") + "'.", Map.of("class", owner.toString(), "method",
                    selector), "Corregir method: el selector (o selector/aridad) del método con el condicional.");
        }
        if (found.size() > 1) {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, owner + " sobrecarga '" + selector
                            + "': hay que decir cuál con selector/aridad.")
                    .withSubcode("OVERLOADED_SELECTOR")
                    .withEvidence(Map.of("class", owner.toString(), "method", selector, "arities",
                            found.stream().map(candidate -> candidate.getParameters().size()).toList()))
                    .requiring("Reenviar con method: selector/aridad."));
        }
        return found.getFirst();
    }

    private static Optional<VariableDeclarator> instanceField(TypeDeclaration<?> type, String name) {
        return type.getFields().stream().filter(found -> !found.isStatic())
                .flatMap(found -> found.getVariables().stream())
                .filter(variable -> variable.getNameAsString().equals(name)).findFirst();
    }

    /** El rol del discriminador, o el rechazo de forma. */
    private ClassName role(DomainSnapshot snapshot, Type type, boolean varArgs) {
        Map<String, Object> evidence = Map.of("class", owner.toString(), "discriminator", discriminator, "type",
                type.toString());
        String withRoles = "Primero el rol con defineRole, cada caso con addImplementor y el colaborador con"
                + " generalizeCollaborator; después reintentar.";
        if (varArgs || !type.isClassOrInterfaceType() || type.asClassOrInterfaceType().getScope().isPresent()
                || type.asClassOrInterfaceType().getTypeArguments().isPresent()) {
            throw precondition("DISCRIMINATOR_NOT_A_ROLE", "El tipo de '" + discriminator + "' (" + type + ") no es un rol"
                    + " del dominio.", evidence, withRoles);
        }
        String name = type.asClassOrInterfaceType().getNameAsString();
        ClassName declared;
        try {
            declared = new ClassName(name);
        } catch (IllegalArgumentException e) {
            throw precondition("DISCRIMINATOR_NOT_A_ROLE", "El tipo de '" + discriminator + "' (" + type + ") no es un rol"
                    + " del dominio.", evidence, withRoles);
        }
        if (roleName.filter(requested -> !requested.equals(declared)).isPresent()) {
            ClassName requested = roleName.get();
            if (snapshot.contains(requested)) {
                throw precondition("ROLE_MISMATCH", "roleName (" + requested + ") no es el tipo declarado de '"
                        + discriminator + "' (" + declared + ").", evidence, "Omitir roleName, o pedirlo igual al tipo"
                        + " del discriminador; si el discriminador tiene que pasar al rol, generalizeCollaborator.");
            }
            throw precondition("ROLE_NOT_FOUND", "El rol " + requested + " no existe: crear un rol nuevo desde un instanceof"
                    + " todavía no está disponible.", Map.of("roleName", requested.toString()), withRoles);
        }
        if (!snapshot.contains(declared)) {
            throw precondition("DISCRIMINATOR_NOT_A_ROLE", "El tipo de '" + discriminator + "' (" + declared + ") no es"
                    + " una clase del dominio.", evidence, withRoles);
        }
        TypeDeclaration<?> declaration = snapshot.inspect(declared, found -> found).orElseThrow();
        boolean typeCode = TypeCodeShape.of(declaration).isPresent()
                || declaration instanceof EnumDeclaration enumeration && EnumCases.whyNot(enumeration).isEmpty();
        if (typeCode) {
            throw precondition("DISCRIMINATOR_IS_A_TYPE_CODE", declared + " es un código de tipo, no un rol.", evidence,
                    "replaceTypeCodeWithState con class " + owner + " y el campo que guarda el " + declared
                            + ": convierte el código en un rol con un estado por constante.");
        }
        if (!(declaration instanceof ClassOrInterfaceDeclaration roleDeclaration) || !roleDeclaration.isInterface()
                || !roleDeclaration.getTypeParameters().isEmpty()) {
            throw precondition("DISCRIMINATOR_NOT_A_ROLE", declared + " no es un rol (una interfaz del dominio sin"
                    + " parámetros de tipo).", evidence, withRoles);
        }
        return declared;
    }

    /** Los implementadores del rol en el dominio; {@code OPEN_SET} si el conjunto no es cerrado y plano. */
    private Map<String, TypeDeclaration<?>> implementors(DomainSnapshot snapshot, ClassName role,
            TypeDeclaration<?> ownerType) {
        Map<String, TypeDeclaration<?>> implementors = new TreeMap<>();
        List<String> problems = new ArrayList<>();
        Set<String> roleNames = rolesExtending(snapshot, role.toString());
        roleNames.stream().filter(name -> !name.equals(role.toString()))
                .forEach(name -> problems.add(name + " extiende el rol"));
        for (ClassName name : snapshot.classNames()) {
            TypeDeclaration<?> type = snapshot.inspect(name, found -> found).orElseThrow();
            for (TypeDeclaration<?> inner : type.findAll(TypeDeclaration.class, found -> found != type)) {
                if (inner instanceof NodeWithImplements<?> implementing && implementing.getImplementedTypes().stream()
                        .anyMatch(found -> roleNames.contains(found.getNameAsString()))) {
                    problems.add(name + "." + inner.getNameAsString() + " implementa el rol dentro de otra clase");
                }
            }
            type.findAll(ObjectCreationExpr.class, creation -> creation.getAnonymousClassBody().isPresent()
                            && roleNames.contains(creation.getType().getNameAsString()))
                    .forEach(creation -> problems.add(name + " implementa el rol con una clase anónima"));
            boolean implementsRole = type instanceof NodeWithImplements<?> implementing && implementing.getImplementedTypes()
                    .stream().anyMatch(found -> found.getNameAsString().equals(role.toString()));
            if (!implementsRole) {
                continue;
            }
            if (type instanceof ClassOrInterfaceDeclaration declaration && !declaration.isInterface()
                    && !declaration.isAbstract() && declaration.isFinal() || type instanceof RecordDeclaration) {
                implementors.put(name.toString(), type);
            } else if (type instanceof ClassOrInterfaceDeclaration declaration && !declaration.isInterface()
                    && !declaration.isAbstract()) {
                problems.add(name + " implementa el rol y no es final: una subclase, en el dominio o fuera, sería otro"
                        + " caso que la operación no ve");
            } else if (!(type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface())) {
                problems.add(name + " implementa el rol y no es una clase concreta ni un record");
            }
        }
        if (implementors.isEmpty()) {
            problems.add(role + " no tiene implementadores en el dominio");
        }
        if (implementors.containsKey(owner.toString()) || owner.equals(role)) {
            problems.add(owner + " es uno de los casos");
        }
        if (!problems.isEmpty()) {
            throw precondition("OPEN_SET", "Los casos de " + role + " no forman un conjunto cerrado y plano: "
                    + String.join("; ", problems) + ".", Map.of("role", role.toString(), "items", problems),
                    "El cambio está en la jerarquía del rol: pedir revisión humana con escalate.");
        }
        boolean functional = snapshot.inspect(role, found -> found.getMethods().stream()
                .filter(found2 -> !found2.isStatic() && !found2.isDefault()).count() == 1).orElse(false);
        List<String> outside = snapshot.outsideImplementorsOf(roleNames, functional);
        if (!outside.isEmpty()) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay código fuera del dominio que"
                            + " implementa " + role + " o lo nombra con una lambda (" + String.join(", ", outside)
                            + "): un mensaje nuevo del rol lo dejaría sin compilar.")
                    .withSubcode("IMPLEMENTOR_OUTSIDE_DOMAIN")
                    .withEvidence(Map.of("items", outside.stream().map(site -> (Object) Map.of("site", site)).toList()))
                    .requiring("Un humano adapta esos fuentes: pedirlo con escalate.")
                    .notValid("borrar o editar esos fuentes por fuera del protocolo"));
        }
        return implementors;
    }

    /** El rol y las interfaces del dominio (también anidadas) que lo extienden, directa o transitivamente. */
    private static Set<String> rolesExtending(DomainSnapshot snapshot, String role) {
        Set<String> names = new LinkedHashSet<>(List.of(role));
        List<ClassOrInterfaceDeclaration> interfaces = new ArrayList<>();
        for (ClassName name : snapshot.classNames()) {
            snapshot.inspect(name, found -> found).ifPresent(type -> interfaces.addAll(type.findAll(
                    ClassOrInterfaceDeclaration.class, ClassOrInterfaceDeclaration::isInterface)));
        }
        boolean grew = true;
        while (grew) {
            grew = false;
            for (ClassOrInterfaceDeclaration found : interfaces) {
                if (!names.contains(found.getNameAsString()) && found.getExtendedTypes().stream()
                        .anyMatch(extended -> names.contains(extended.getNameAsString()))) {
                    grew = names.add(found.getNameAsString());
                }
            }
        }
        return names;
    }

    private static Set<String> domainTypes(DomainSnapshot snapshot, boolean interfaces) {
        Set<String> names = new HashSet<>();
        for (ClassName name : snapshot.classNames()) {
            snapshot.inspect(name, found -> found).ifPresent(type -> {
                boolean isInterface = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
                if (isInterface == interfaces) {
                    names.add(name.toString());
                }
            });
        }
        return names;
    }

    // ---- Preparación y residuo ----

    /**
     * Prepara el cuerpo (una copia) para especializar: cada variable de patrón ligada al discriminador
     * ({@code d instanceof Tarjeta t}, {@code case Tarjeta t ->}) se reemplaza por {@link ImplementorCases#PATTERN_VARIABLE}
     * y la etiqueta de tipo de un {@code switch} sobre el discriminador pasa a ser el nombre del caso ({@code case Tarjeta}),
     * el {@code default} (el propio rol) o desaparece (una clase que no implementa el rol). Devuelve si hay alguna
     * prueba de tipo sobre el discriminador.
     */
    private boolean prepare(BlockStmt body, Set<String> implementors, String role, boolean isField, Set<String> ownerNames,
            Residue residue) {
        boolean tests = false;
        Set<String> patternVariables = new LinkedHashSet<>();
        for (InstanceOfExpr test : body.findAll(InstanceOfExpr.class, found -> isDiscriminator(found.getExpression(), isField))) {
            tests = true;
            if (test.getPattern().isPresent()) {
                if (test.getPattern().get() instanceof TypePatternExpr typePattern) {
                    patternVariables.add(typePattern.getNameAsString());
                    test.replace(new InstanceOfExpr(test.getExpression().clone(), (ReferenceType) typePattern.getType().clone()));
                } else {
                    residue.add("UNFOLDABLE_TEST", where(), "", test.toString(), "un patrón de record");
                }
            }
        }
        List<Node> switches = body.findAll(Node.class, found -> found instanceof SwitchStmt statement
                && isDiscriminator(statement.getSelector(), isField) || found instanceof SwitchExpr expression
                        && isDiscriminator(expression.getSelector(), isField));
        for (Node node : switches) {
            tests = true;
            NodeList<SwitchEntry> entries = node instanceof SwitchStmt statement ? statement.getEntries()
                    : ((SwitchExpr) node).getEntries();
            for (SwitchEntry entry : new ArrayList<>(entries)) {
                if (entry.getLabels().size() != 1 || !(entry.getLabels().get(0) instanceof TypePatternExpr pattern)) {
                    continue;
                }
                patternVariables.add(pattern.getNameAsString());
                String type = pattern.getType().asString();
                if (implementors.contains(type)) {
                    entry.setLabels(new NodeList<>(new NameExpr(type)));
                } else if (type.equals(role)) {
                    entry.setLabels(new NodeList<>());
                    entry.setDefault(true);
                } else {
                    residue.add("UNFOLDABLE_TEST", where(), "", entry.getLabels().toString(), "una etiqueta de tipo que no"
                            + " es el rol ni uno de sus implementadores");
                }
            }
        }
        for (String variable : patternVariables) {
            boolean ambiguous = body.findAll(VariableDeclarator.class, found -> found.getNameAsString().equals(variable))
                    .size() + body.findAll(Parameter.class, found -> found.getNameAsString().equals(variable)).size()
                    + body.findAll(PatternExpr.class, found -> found instanceof TypePatternExpr typePattern
                            && typePattern.getNameAsString().equals(variable)).size() > 0;
            boolean assigned = !body.findAll(AssignExpr.class, assign -> assign.getTarget() instanceof NameExpr target
                    && target.getNameAsString().equals(variable)).isEmpty();
            if (ambiguous || assigned) {
                residue.add("UNFOLDABLE_TEST", where(), "", variable, "la variable de patrón se declara otra vez o se"
                        + " reasigna");
                continue;
            }
            if (ownerNames == null || ownerNames.contains(variable)) {
                residue.add("UNFOLDABLE_TEST", where(), "", variable, ownerNames == null ? "no se puede saber si la variable"
                        + " de patrón tapa un campo heredado o importado del dueño" : "la variable de patrón se llama como un"
                        + " campo del dueño (propio, heredado o importado): fuera del alcance del patrón el nombre es el campo");
                continue;
            }
            body.findAll(NameExpr.class, name -> name.getNameAsString().equals(variable))
                    .forEach(name -> name.replace(new NameExpr(ImplementorCases.PATTERN_VARIABLE)));
        }
        return tests;
    }

    /** Un envío al discriminador que todos los implementadores contestan con una constante estática (E-113). */
    private Optional<MethodCallExpr> constantLabel(BlockStmt body, boolean isField,
            Map<String, TypeDeclaration<?>> implementors) {
        return body.findAll(MethodCallExpr.class, call -> call.getScope().filter(scope -> isDiscriminator(scope, isField))
                .isPresent()).stream().filter(call -> implementors.values().stream().allMatch(implementor ->
                        implementor.getMethodsByName(call.getNameAsString()).stream()
                                .filter(method -> method.getParameters().size() == call.getArguments().size())
                                .anyMatch(method -> method.getBody().filter(found -> found.getStatements().size() == 1
                                        && found.getStatement(0) instanceof ReturnStmt returned
                                        && returned.getExpression().filter(value -> value instanceof FieldAccessExpr access
                                                && access.getScope() instanceof NameExpr).isPresent()).isPresent())))
                .findFirst();
    }

    private boolean isDiscriminator(Expression expression, boolean isField) {
        return expression instanceof NameExpr name && name.getNameAsString().equals(discriminator)
                || isField && expression instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                        && access.getNameAsString().equals(discriminator);
    }

    private static boolean declares(MethodDeclaration method, BlockStmt body, String name) {
        return method.getParameters().stream().anyMatch(parameter -> parameter.getNameAsString().equals(name))
                || !body.findAll(VariableDeclarator.class, found -> found.getNameAsString().equals(name)).isEmpty()
                || !body.findAll(Parameter.class, found -> found.getNameAsString().equals(name)).isEmpty();
    }

    /** Pruebas de tipo que quedaron sin plegar y el caso dentro de una clase anónima o local. */
    private void leftovers(BlockStmt body, String implementor, Residue residue) {
        body.walk(Node.class, node -> {
            if (node instanceof InstanceOfExpr test && CaseMark.isMarked(test.getExpression())) {
                residue.add("UNFOLDABLE_TEST", where(), implementor, test.toString(), "un instanceof que no se pudo plegar");
            } else if (node instanceof SwitchStmt statement && CaseMark.isMarked(statement.getSelector())
                    || node instanceof SwitchExpr expression && CaseMark.isMarked(expression.getSelector())) {
                residue.add("UNFOLDABLE_TEST", where(), implementor, node.toString(), "un switch sobre el discriminador que"
                        + " no se pudo podar (una guarda, un patrón de record, una etiqueta desconocida)");
            } else if (node instanceof NameExpr name && name.getNameAsString().equals(ImplementorCases.PATTERN_VARIABLE)
                    && !CaseMark.isMarked(name)) {
                residue.add("UNFOLDABLE_TEST", where(), implementor, name.toString(), "una variable de patrón sin caso");
            } else if (node instanceof Expression expression && CaseMark.isMarked(expression) && insideNestedClass(expression)) {
                residue.add("UNFOLDABLE_TEST", where(), implementor, expression.getParentNode().orElse(expression).toString(),
                        "el discriminador dentro de una clase anónima o local: this sería otro objeto");
            }
        });
    }

    private static boolean insideNestedClass(Node node) {
        return node.findAncestor(Node.class, ancestor -> ancestor instanceof ObjectCreationExpr creation
                && creation.getAnonymousClassBody().isPresent() || ancestor instanceof LocalClassDeclarationStmt).isPresent();
    }

    /**
     * El discriminador tiene el tipo estático del rol; {@code this}, el del implementador. Si eso puede elegir otra
     * sobrecarga, no se traslada ({@code OVERLOAD_BY_CASE}): como argumento de un método o constructor del dominio que
     * en esa posición recibe un implementador u otra interfaz del caso, o como receptor de un mensaje que el implementador
     * sobrecarga con una firma que el rol no tiene.
     */
    private void overloads(BlockStmt body, String implementor, TypeDeclaration<?> type, TypeDeclaration<?> roleType,
            DomainSnapshot snapshot, ClassName role, Residue residue) {
        Set<String> specific = new HashSet<>();
        if (type instanceof NodeWithImplements<?> implementing) {
            implementing.getImplementedTypes().forEach(found -> specific.add(found.getNameAsString()));
        }
        if (type instanceof ClassOrInterfaceDeclaration declaration) {
            declaration.getExtendedTypes().forEach(found -> specific.add(found.getNameAsString()));
        }
        specific.remove(role.toString());
        boolean onlyTheRole = specific.isEmpty();
        specific.add(implementor);
        for (Expression mark : body.findAll(Expression.class, found -> CaseMark.isMarked(found)
                && ImplementorCases.isDiscriminator(found))) {
            Node parent = mark.getParentNode().orElse(null);
            if (parent instanceof InstanceOfExpr || parent instanceof SwitchStmt || parent instanceof SwitchExpr) {
                continue;
            }
            if (parent instanceof MethodCallExpr call && call.getScope().filter(scope -> scope == mark).isPresent()) {
                Set<String> roleSignatures = signatures(roleType, call.getNameAsString(), call.getArguments().size());
                boolean extra = type.getMethodsByName(call.getNameAsString()).stream()
                        .filter(found -> found.getParameters().size() == call.getArguments().size())
                        .map(ConditionalReplacementRequest::signature)
                        .anyMatch(found -> !roleSignatures.contains(found) && !OBJECT_PROTOCOL.contains(found));
                if (extra) {
                    residue.add("OVERLOAD_BY_CASE", where(), implementor, call.toString(), implementor + " sobrecarga '"
                            + call.getNameAsString() + "' con una firma que el rol no tiene");
                }
            } else if (parent instanceof MethodCallExpr || parent instanceof ObjectCreationExpr) {
                String name = parent instanceof MethodCallExpr call ? call.getNameAsString()
                        : ((ObjectCreationExpr) parent).getType().getNameAsString();
                NodeList<Expression> arguments = parent instanceof MethodCallExpr call ? call.getArguments()
                        : ((ObjectCreationExpr) parent).getArguments();
                int index = -1;
                for (int position = 0; position < arguments.size(); position++) {
                    if (arguments.get(position) == mark) {
                        index = position;
                    }
                }
                if (index < 0 || !onlyTheRole || receivesCase(snapshot, name, arguments.size(), index, specific,
                        parent instanceof ObjectCreationExpr)) {
                    residue.add("OVERLOAD_BY_CASE", where(), implementor, parent.toString(), "el discriminador pasa como"
                            + " argumento y con el tipo de " + implementor + " (" + specific + ") podría elegir otra"
                            + " sobrecarga");
                }
            } else if (!keepsItsType(mark, parent)) {
                residue.add("OVERLOAD_BY_CASE", where(), implementor, parent == null ? mark.toString() : parent.toString(),
                        "un uso del discriminador cuyo tipo pasaría de " + role + " a " + implementor + " (var, ternario,"
                                + " cast, lambda, campo)");
            }
        }
    }

    /**
     * Las posiciones donde reemplazar el discriminador (de tipo el rol) por {@code this} (de tipo el implementador) no
     * cambia nada más que el tipo estático de esa expresión: {@code ==}/{@code !=}, la concatenación, un {@code return}
     * fuera de una lambda (el tipo de retorno está escrito) y una asignación o inicialización con el tipo escrito.
     */
    private static boolean keepsItsType(Expression mark, Node parent) {
        if (parent instanceof BinaryExpr binary) {
            return switch (binary.getOperator()) {
                case EQUALS, NOT_EQUALS, PLUS -> true;
                default -> false;
            };
        }
        if (parent instanceof ReturnStmt) {
            return mark.findAncestor(LambdaExpr.class).isEmpty();
        }
        if (parent instanceof VariableDeclarator variable) {
            return !variable.getType().isVarType();
        }
        if (parent instanceof AssignExpr assign) {
            return assign.getValue() == mark && assign.getOperator() == AssignExpr.Operator.ASSIGN;
        }
        return parent instanceof EnclosedExpr enclosed
                && enclosed.getParentNode().filter(grand -> grand instanceof BinaryExpr)
                        .isPresent() && keepsItsType(enclosed, enclosed.getParentNode().get());
    }

    private static Set<String> signatures(TypeDeclaration<?> type, String name, int arity) {
        Set<String> signatures = new HashSet<>();
        type.getMethodsByName(name).stream().filter(found -> found.getParameters().size() == arity)
                .forEach(found -> signatures.add(signature(found)));
        return signatures;
    }

    private static String signature(MethodDeclaration method) {
        List<String> types = method.getParameters().stream().map(parameter -> parameter.getType().asString()).toList();
        return method.getNameAsString() + "/" + String.join(",", types);
    }

    private static boolean receivesCase(DomainSnapshot snapshot, String name, int arity, int index, Set<String> specific,
            boolean constructor) {
        for (ClassName className : snapshot.classNames()) {
            TypeDeclaration<?> type = snapshot.inspect(className, found -> found).orElseThrow();
            List<CallableDeclaration<?>> callables = new ArrayList<>();
            if (constructor) {
                if (className.toString().equals(name)) {
                    callables.addAll(type.getConstructors());
                }
            } else {
                callables.addAll(type.getMethodsByName(name));
            }
            for (CallableDeclaration<?> callable : callables) {
                if (callable.getParameters().size() == arity && index < arity
                        && specific.contains(callable.getParameter(index).getType().asString())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Un nombre del cuerpo que en el implementador nombraría otra cosa: un campo del implementador o un estático del
     * dueño ({@code OWNER_STATE_IN_BRANCH}). Los parámetros, las locales y los campos de instancia del dueño (que pasan
     * como parámetros) no cuentan.
     */
    private void captures(BlockStmt body, String implementor, TypeDeclaration<?> type, TypeDeclaration<?> ownerType,
            MethodDeclaration method, Set<String> ownerNames, Set<String> ownerNested, Set<String> implementorNames,
            Set<String> implementorNested, Residue residue) {
        Set<String> captured = new HashSet<>();
        type.getFields().forEach(found -> found.getVariables().forEach(variable -> captured.add(variable.getNameAsString())));
        ownerType.getFields().stream().filter(FieldDeclaration::isStatic)
                .forEach(found -> found.getVariables().forEach(variable -> captured.add(variable.getNameAsString())));
        Set<String> ownerInstance = new HashSet<>();
        ownerType.getFields().stream().filter(found -> !found.isStatic())
                .forEach(found -> found.getVariables().forEach(variable -> ownerInstance.add(variable.getNameAsString())));
        captured.removeAll(ownerInstance);
        Set<String> local = new HashSet<>();
        method.getParameters().forEach(parameter -> local.add(parameter.getNameAsString()));
        body.findAll(VariableDeclarator.class).forEach(variable -> local.add(variable.getNameAsString()));
        body.findAll(Parameter.class).forEach(parameter -> local.add(parameter.getNameAsString()));
        body.findAll(TypePatternExpr.class).forEach(pattern -> local.add(pattern.getNameAsString()));
        body.findAll(NameExpr.class, name -> !CaseMark.isMarked(name) && captured.contains(name.getNameAsString())
                        && !local.contains(name.getNameAsString()))
                .forEach(name -> residue.add("OWNER_STATE_IN_BRANCH", where(), implementor, name.toString(), "el nombre '"
                        + name + "' sería otra cosa en " + implementor + " (un campo suyo o un estático del dueño)"));
        body.findAll(NameExpr.class, name -> !CaseMark.isMarked(name) && !captured.contains(name.getNameAsString())
                        && !local.contains(name.getNameAsString()) && !ownerInstance.contains(name.getNameAsString())
                        && !name.getNameAsString().equals(ImplementorCases.PATTERN_VARIABLE) && !typeLike(name, ownerNames)
                        && !harmlessLabel(name, ownerNames, implementorNames))
                .forEach(name -> residue.add("OWNER_STATE_IN_BRANCH", where(), implementor, name.toString(), "el nombre '"
                        + name + "' no se declara en " + owner + " ni en el método (heredado, de una interfaz o importado):"
                        + " en " + implementor + " podría nombrar otra cosa"));
        Set<String> nested = new HashSet<>(ownerNested);
        nested.addAll(implementorNested);
        Set<String> typesUsed = new LinkedHashSet<>();
        body.findAll(NameExpr.class, name -> typeLike(name, ownerNames)).forEach(name -> typesUsed.add(name.getNameAsString()));
        body.findAll(ClassOrInterfaceType.class, found -> found.getScope().isEmpty())
                .forEach(found -> typesUsed.add(found.getNameAsString()));
        typesUsed.stream().filter(nested::contains).forEach(name -> residue.add("OWNER_STATE_IN_BRANCH", where(),
                implementor, name, "el tipo '" + name + "' está anidado en " + owner + ", en uno de sus supertipos o en "
                        + implementor + ": en el implementador podría nombrar otro tipo"));
    }

    /**
     * Los nombres de los tipos anidados (a cualquier profundidad, también locales) de un tipo y de sus supertipos del
     * dominio. Los supertipos de fuera del dominio no se miran.
     */
    private static Set<String> nestedTypes(DomainSnapshot snapshot, TypeDeclaration<?> start) {
        Set<String> names = new HashSet<>();
        List<TypeDeclaration<?>> pending = new ArrayList<>(List.of(start));
        Set<String> visited = new HashSet<>();
        while (!pending.isEmpty()) {
            TypeDeclaration<?> type = pending.removeLast();
            if (!visited.add(type.getNameAsString())) {
                continue;
            }
            type.findAll(TypeDeclaration.class, found -> found != type).forEach(found -> names.add(found.getNameAsString()));
            List<ClassOrInterfaceType> supertypes = new ArrayList<>();
            if (type instanceof ClassOrInterfaceDeclaration declaration) {
                supertypes.addAll(declaration.getExtendedTypes());
            }
            if (type instanceof NodeWithImplements<?> implementing) {
                supertypes.addAll(implementing.getImplementedTypes());
            }
            for (ClassOrInterfaceType supertype : supertypes) {
                snapshot.classNames().stream().filter(name -> name.toString().equals(supertype.getNameAsString()))
                        .findFirst().flatMap(name -> snapshot.inspect(name, declared -> declared)).ifPresent(pending::add);
            }
        }
        return names;
    }

    /**
     * Una etiqueta de {@code switch} ({@code case NORMAL:}) que ni el dueño ni el implementador ven como campo: es una
     * constante del enum del selector y nombra lo mismo en los dos. Una constante heredada o de una interfaz
     * ({@code case TOPE:}) no (caso {@code rv_c03}).
     */
    private static boolean harmlessLabel(NameExpr name, Set<String> ownerNames, Set<String> implementorNames) {
        return name.getParentNode().orElse(null) instanceof SwitchEntry && ownerNames != null && implementorNames != null
                && !ownerNames.contains(name.getNameAsString()) && !implementorNames.contains(name.getNameAsString());
    }

    private static final Set<String> PACKAGE_ROOTS = Set.of("java", "javax", "jdk", "com", "org", "net");

    /**
     * Un nombre que es el tipo o el paquete de un acceso calificado ({@code Dinero.CERO}, {@code Math.max},
     * {@code java.util.Objects}). Una constante en mayúsculas ({@code TOPE.sumar(x)}) no es un tipo, ni lo es un nombre
     * que el dueño ve como campo ({@code Tope.sumar(x)} con {@code Tope} heredado, {@code com.sumar(x)}); si no se puede
     * saber qué campos ve el dueño ({@code ownerNames} null), ningún calificador cuenta como tipo (revisión de las
     * correcciones de la 9b, D-120). Que el tipo signifique lo mismo en el implementador lo mira {@link #nestedTypes}.
     */
    private static boolean typeLike(NameExpr name, Set<String> ownerNames) {
        if (ownerNames == null || ownerNames.contains(name.getNameAsString())) {
            return false;
        }
        Node parent = name.getParentNode().orElse(null);
        boolean scope = parent instanceof FieldAccessExpr access && access.getScope() == name
                || parent instanceof MethodCallExpr call && call.getScope().filter(found -> found == name).isPresent()
                || parent instanceof MethodReferenceExpr reference
                        && reference.getScope() == name;
        String text = name.getNameAsString();
        return scope && (PACKAGE_ROOTS.contains(text)
                || Character.isUpperCase(text.charAt(0)) && !text.equals(text.toUpperCase(Locale.ROOT)));
    }

    /**
     * Los nombres que el cuerpo del dueño puede ver sin declararlos: sus campos, los de sus superclases e interfaces del
     * dominio y los importados estáticamente. {@code null} si no se pueden saber (una superclase de fuera del dominio o
     * un import estático con {@code *}).
     */
    private static Set<String> namesSeenBy(DomainSnapshot snapshot, TypeDeclaration<?> ownerType) {
        Set<String> names = new HashSet<>();
        List<TypeDeclaration<?>> pending = new ArrayList<>(List.of(ownerType));
        Set<String> visited = new HashSet<>();
        while (!pending.isEmpty()) {
            TypeDeclaration<?> type = pending.removeLast();
            if (!visited.add(type.getNameAsString())) {
                continue;
            }
            type.getFields().forEach(found -> found.getVariables().forEach(variable -> names.add(variable.getNameAsString())));
            List<ClassOrInterfaceType> supertypes = new ArrayList<>();
            if (type instanceof ClassOrInterfaceDeclaration declaration) {
                supertypes.addAll(declaration.getExtendedTypes());
            }
            if (type instanceof NodeWithImplements<?> implementing) {
                supertypes.addAll(implementing.getImplementedTypes());
            }
            for (var supertype : supertypes) {
                Optional<TypeDeclaration<?>> found = snapshot.classNames().stream()
                        .filter(name -> name.toString().equals(supertype.getNameAsString())).findFirst()
                        .flatMap(name -> snapshot.inspect(name, declared -> declared));
                if (found.isEmpty()) {
                    return null;
                }
                pending.add(found.get());
            }
        }
        Optional<CompilationUnit> unit = ownerType.findCompilationUnit();
        for (ImportDeclaration imported : unit.map(CompilationUnit::getImports)
                .orElse(new NodeList<>())) {
            if (imported.isStatic() && imported.isAsterisk()) {
                return null;
            }
            if (imported.isStatic()) {
                names.add(imported.getName().getIdentifier());
            }
        }
        return names;
    }

    private static final Set<String> NULL_CHECKS = Set.of("isNull", "nonNull", "requireNonNull", "requireNonNullElse",
            "requireNonNullElseGet", "ofNullable");

    /**
     * El refactoring supone que el discriminador no es null (D-117.3, decisión del usuario en D-120): un cuerpo que lo
     * pregunta explícitamente ({@code == null}, {@code != null}, {@code Objects.isNull}/{@code nonNull}/
     * {@code requireNonNull}, {@code Optional.ofNullable}) tiene una rama para null que el envío al rol no conserva.
     */
    private void nullChecks(MethodDeclaration method, boolean isField, Residue residue) {
        method.getBody().orElseThrow().walk(Node.class, node -> {
            boolean check = node instanceof BinaryExpr binary
                    && (binary.getOperator() == BinaryExpr.Operator.EQUALS
                            || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)
                    && (binary.getLeft().isNullLiteralExpr() && isDiscriminator(unwrapped(binary.getRight()), isField)
                            || binary.getRight().isNullLiteralExpr() && isDiscriminator(unwrapped(binary.getLeft()), isField))
                    || node instanceof MethodCallExpr call && NULL_CHECKS.contains(call.getNameAsString())
                            && call.getArguments().stream().anyMatch(argument -> isDiscriminator(unwrapped(argument), isField));
            if (check) {
                residue.add("UNFOLDABLE_TEST", where(), "", node.toString(), "pregunta si el discriminador es null: el"
                        + " refactoring supone que no lo es y la rama de null se perdería");
            }
        });
    }

    private static Expression unwrapped(Expression expression) {
        Expression value = expression;
        while (value.isEnclosedExpr()) {
            value = value.asEnclosedExpr().getInner();
        }
        return value;
    }

    private void assignsDiscriminator(MethodDeclaration method, boolean isField, Residue residue) {
        method.getBody().orElseThrow().walk(Node.class, node -> {
            Expression target = node instanceof AssignExpr assign ? assign.getTarget()
                    : node instanceof UnaryExpr unary && switch (unary.getOperator()) {
                        case PREFIX_INCREMENT, PREFIX_DECREMENT, POSTFIX_INCREMENT, POSTFIX_DECREMENT -> true;
                        default -> false;
                    } ? unary.getExpression() : null;
            if (target != null && isDiscriminator(target, isField)) {
                residue.add("OWNER_STATE_IN_BRANCH", where(), "", node.toString(), "reasigna el discriminador");
            }
        });
    }

    /**
     * Un campo discriminador reasignable: el implementador se elige al principio del método, así que el original no
     * puede leer el campo después de un envío o una construcción que, por un camino de vuelta, podría reasignarlo. Un
     * envío al propio discriminador también cuenta (el implementador puede reasignar el campo del dueño, revisión de los
     * pasos 8 en adelante, D-120): solo puede ser el último uso del campo.
     */
    private void readAfterASend(MethodDeclaration method, Residue residue) {
        BlockStmt body = method.getBody().orElseThrow();
        Optional<Node> firstSend = body.findAll(Node.class, node -> node.getRange().isPresent()
                && (node instanceof MethodCallExpr || node instanceof ObjectCreationExpr))
                .stream().min((one, other) -> one.getRange().get().end.compareTo(other.getRange().get().end));
        if (firstSend.isEmpty()) {
            return;
        }
        var end = firstSend.get().getRange().get().end;
        body.findAll(Expression.class, node -> isDiscriminator(node, true) && node.getRange().isPresent()
                        && node.getRange().get().begin.isAfter(end)).stream().findFirst()
                .ifPresent(read -> residue.add("OWNER_STATE_IN_BRANCH", where(), "", read.getParentNode().orElse(read)
                        .toString(), "el campo discriminador es reasignable y se lee después de " + firstSend.get()
                        + ", que podría reasignarlo: el implementador se elige al principio del método"));
    }

    private RejectedException precondition(String subcode, String reason, Map<String, Object> evidence, String required) {
        return new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, reason).withSubcode(subcode)
                .withEvidence(evidence).requiring(required));
    }

    private static String requiredFor(String subcode) {
        return switch (subcode) {
            case "UNFOLDABLE_TEST" -> "La prueba de tipo tiene que ser instanceof (con o sin variable), un switch por"
                    + " patrón sin guardas o una bandera que cada implementador contesta con un literal; si no se puede"
                    + " escribir así con las operaciones del protocolo, pedir revisión humana con escalate.";
            case "OWNER_STATE_IN_BRANCH" -> "Solo se traslada la forma de valor: el método no asigna campos, no llama a"
                    + " métodos propios, no usa this ni super y lee solo campos final del dueño. Si no se puede dejar así con"
                    + " las operaciones del protocolo, escalate.";
            case "OVERLOAD_BY_CASE" -> "Quitar la sobrecarga que depende del tipo del caso (removeMethod), o pedir revisión"
                    + " humana con escalate.";
            default -> "Pedir revisión humana con escalate.";
        };
    }

    // ---- Plan ----

    /** El resultado ya decidido: el mensaje nuevo del rol, su versión en cada implementador y el método que delega. */
    final class Plan {

        private final ClassName role;
        private final String message;
        private final MethodDeclaration method;
        private final boolean discriminatorIsParameter;
        private final TranslatableShape shape;
        private final List<String> implementors;
        private final TypeDeclaration<?> ownerType;
        private final Set<String> folded;
        private final MethodDeclaration signature;

        Plan(ClassName role, String message, MethodDeclaration method, boolean discriminatorIsParameter,
                TranslatableShape shape, Set<String> implementors, TypeDeclaration<?> ownerType, Set<String> folded) {
            this.role = role;
            this.message = message;
            this.method = method;
            this.discriminatorIsParameter = discriminatorIsParameter;
            this.shape = shape;
            this.implementors = List.copyOf(implementors);
            this.ownerType = ownerType;
            this.folded = Set.copyOf(folded);
            this.signature = signature();
        }

        private MethodDeclaration signature() {
            MethodDeclaration declared = new MethodDeclaration();
            declared.setName(message);
            declared.setType(method.getType().clone());
            NodeList<Parameter> parameters = new NodeList<>();
            method.getParameters().stream().filter(parameter -> !parameter.getNameAsString().equals(discriminator))
                    .forEach(parameter -> parameters.add(parameter.clone()));
            Map<String, Type> fieldTypes = new LinkedHashMap<>();
            ownerType.getFields().forEach(found -> found.getVariables()
                    .forEach(variable -> fieldTypes.put(variable.getNameAsString(), variable.getType())));
            shape.fieldsRead().forEach(field -> parameters.add(new Parameter(fieldTypes.get(field).clone(), field)));
            declared.setParameters(parameters);
            declared.setThrownExceptions(new NodeList<>(method.getThrownExceptions().stream()
                    .map(thrown -> (ReferenceType) thrown.clone()).toList()));
            declared.removeBody();
            return declared;
        }

        List<Rejection> verify(DomainSnapshot snapshot) {
            List<Rejection> rejections = new ArrayList<>();
            if (signature.getParameters().isEmpty() && RoleContract.isLooseData(signature.getType(), role, snapshot)) {
                rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El rol " + role + " tendría el mensaje '" + message
                                + "', que no recibe nada y devuelve un " + signature.getType() + ": es un dato de cada caso,"
                                + " no un comportamiento.")
                        .withSubcode("ROLE_ACCESSOR")
                        .withEvidence(Map.of("role", role.toString(), "member", message + "/0", "returnType",
                                signature.getType().toString()))
                        .requiring("Trasladar el método que usa ese dato, no el que lo calcula; si no se puede, escalate.")
                        .notValid("devolver el dato envuelto en un value object sin comportamiento"));
            }
            for (String implementor : implementors) {
                if (RoleContract.refuses(implementation(implementor))) {
                    rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " contestaría el mensaje '"
                                    + message + "' lanzando UnsupportedOperationException: no cumpliría el rol.")
                            .withSubcode("REFUSED_MESSAGE")
                            .withEvidence(Map.of("class", implementor, "role", role.toString(), "member", message + "/"
                                    + signature.getParameters().size()))
                            .requiring("Que el caso diga con la regla del dominio por qué no admite el mensaje; si no se"
                                    + " puede, escalate."));
                }
            }
            return rejections;
        }

        private MethodDeclaration implementation(String implementor) {
            // Las marcas no se clonan (CloneVisitor no copia los datos): se materializa sobre el cuerpo especializado.
            BlockStmt materialized = shape.bodyFor(implementor);
            OrdinalCases.materialize(materialized, implementor, name -> name);
            MethodDeclaration declared = signature.clone();
            declared.setModifiers(Modifier.Keyword.PUBLIC);
            declared.addMarkerAnnotation("Override");
            declared.setBody(materialized.clone());
            return declared;
        }

        ChangeSet changes(DomainSnapshot snapshot) {
            List<ImportDeclaration> imports = new ArrayList<>();
            ownerType.findCompilationUnit().ifPresent(unit -> unit.getImports().stream().filter(found -> !found.isStatic())
                    .forEach(imports::add));
            ChangeSet changes = snapshot.edit(role, type -> {
                type.addMember(signature.clone());
                addImports(type, imports);
            });
            for (String implementor : implementors) {
                MethodDeclaration declared = implementation(implementor);
                changes = changes.followedBy(snapshot.edit(new ClassName(implementor), type -> {
                    type.addMember(declared.clone());
                    addImports(type, imports);
                }));
            }
            changes = changes.followedBy(snapshot.edit(owner, type -> type.getMethodsByName(method.getNameAsString())
                    .stream().filter(found -> found.getParameters().size() == method.getParameters().size()).findFirst()
                    .ifPresent(found -> found.setBody(delegation()))));
            return changes.withNext(next()).toleratingDebt(TYPE_QUESTIONS);
        }

        private BlockStmt delegation() {
            List<String> arguments = new ArrayList<>();
            method.getParameters().stream().filter(parameter -> !parameter.getNameAsString().equals(discriminator))
                    .forEach(parameter -> arguments.add(parameter.getNameAsString()));
            arguments.addAll(shape.fieldsRead());
            String receiver = discriminatorIsParameter ? discriminator : "this." + discriminator;
            String send = receiver + "." + message + "(" + String.join(", ", arguments) + ")";
            String statement = method.getType().isVoidType() ? send + ";" : "return " + send + ";";
            return new GeneratedCode("{\n" + statement + "\n}").statement()
                    .asBlockStmt();
        }

        private List<Map<String, Object>> next() {
            List<Map<String, Object>> next = new ArrayList<>();
            folded.stream().filter(found -> !found.equals("instanceof")).forEach(flag -> next.add(Map.of(
                    "operation", "removeMethod", "selector", flag, "role", role.toString(), "reason", "la bandera '" + flag
                            + "' ya no decide " + owner + "." + selector + ": si se quedó sin emisores, quitarla del rol y"
                            + " de cada implementador con removeMethod")));
            next.add(Map.of("operation", "validateSession", "reason", "cerrar la sesión revisa el rol " + role
                    + " y sus implementadores con las reglas de sesión"));
            next.add(Map.of("assumption", "NON_NULL_DISCRIMINATOR", "discriminator", discriminator, "reason", "se supuso que '"
                    + discriminator + "' nunca es null (D-117.3, D-120): el dominio no puede escribir null; si llega null de"
                    + " fuera, " + owner + "." + selector + " ahora lanza NullPointerException en lugar de seguir por la rama"
                    + " de ningún caso"));
            return next;
        }

        private void addImports(TypeDeclaration<?> type, List<ImportDeclaration> imports) {
            Set<String> used = new HashSet<>();
            type.findAll(ClassOrInterfaceType.class).forEach(found -> used.add(found.getNameAsString()));
            type.findAll(NameExpr.class).forEach(found -> used.add(found.getNameAsString()));
            type.findCompilationUnit().ifPresent(unit -> imports.stream()
                    .filter(found -> found.isAsterisk() || used.contains(found.getName().getIdentifier()))
                    .filter(found -> unit.getImports().stream().noneMatch(present -> present.equals(found)))
                    .forEach(found -> unit.addImport(found.clone())));
        }
    }

    Optional<ParsedResponsibility> responsibility() {
        return responsibility;
    }
}
