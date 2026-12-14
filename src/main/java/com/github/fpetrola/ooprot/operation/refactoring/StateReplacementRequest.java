package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import javax.lang.model.SourceVersion;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.refactoring.cases.CaseSpecializer;
import com.github.fpetrola.ooprot.operation.refactoring.cases.CodePositions;
import com.github.fpetrola.ooprot.operation.refactoring.cases.ConstantFolding;
import com.github.fpetrola.ooprot.operation.refactoring.cases.EnumCases;
import com.github.fpetrola.ooprot.operation.refactoring.cases.MovedMessage;
import com.github.fpetrola.ooprot.operation.refactoring.cases.OrdinalCases;
import com.github.fpetrola.ooprot.operation.refactoring.cases.Residue;
import com.github.fpetrola.ooprot.operation.refactoring.cases.TranslatableShape;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.rules.structure.TypeCodeShape;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.InitializerDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.expr.TypePatternExpr;
import com.github.javaparser.ast.ImportDeclaration;

/**
 * Lo que pidió el agente con {@code replaceTypeCodeWithState} (Fase 9b): la clase dueña, su campo con el código de
 * tipo, el nombre del rol de estado y, opcionales, la responsabilidad del rol y por cada constante el nombre y la
 * responsabilidad de su implementador. {@link #analyze} decide, sobre la foto, si el refactoring se puede hacer sin
 * cambiar el comportamiento y arma el {@link StatePlan}; si no, junta todos los impedimentos en un solo rechazo
 * (falla cerrado, nada a medias).
 */
final class StateReplacementRequest {

    private static final Set<String> EQUALITY_PROTOCOL = Set.of("equals/1", "hashCode/0");
    private static final Set<String> TEXT_PROTOCOL = Set.of("toString/0", "compareTo/1");
    private static final Set<String> INTEGRAL_OR_TEXT = Set.of("byte", "short", "int", "long", "char", "String",
            "Integer", "Long", "java.lang.String");

    private final ClassName owner;
    private final String field;
    private final ClassName role;
    private final Optional<ParsedResponsibility> responsibility;
    private final List<RequestedState> states;
    private final SnippetParser parser;

    private record RequestedState(String constant, Optional<ClassName> name, Optional<ParsedResponsibility> responsibility) {
    }

    private StateReplacementRequest(ClassName owner, String field, ClassName role,
            Optional<ParsedResponsibility> responsibility, List<RequestedState> states, SnippetParser parser) {
        this.owner = owner;
        this.field = field;
        this.role = role;
        this.responsibility = responsibility;
        this.states = List.copyOf(states);
        this.parser = parser;
    }

    static StateReplacementRequest from(OperationRequest request, SnippetParser parser) {
        List<RequestedState> states = new ArrayList<>();
        for (OperationRequest state : request.objects("states")) {
            String constant = state.requiredText("constant");
            if (!SourceVersion.isIdentifier(constant) || SourceVersion.isKeyword(constant)) {
                throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "'" + constant + "' no es el nombre de una"
                                + " constante.")
                        .withSubcode("INVALID_CONSTANT")
                        .withEvidence(Map.of("argument", state.pathOf("constant"), "value", constant,
                                "expected", "el nombre de una constante del código de tipo (por ejemplo EN_CAMINO)"))
                        .requiring("Reenviar con el nombre de una constante del código de tipo."));
            }
            states.add(new RequestedState(constant,
                    state.text("name").map(text -> parser.className(state.pathOf("name"), text)),
                    state.text("responsibility").map(text -> parser.responsibility(state.pathOf("responsibility"), text))));
        }
        return new StateReplacementRequest(parser.className("class", request.requiredText("class")),
                parser.variableName("field", request.requiredText("field")).toString(),
                parser.className("stateRoleName", request.requiredText("stateRoleName")),
                request.text("responsibility").map(text -> parser.responsibility("responsibility", text)), states, parser);
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return analyze(snapshot).changes(snapshot).toleratingInResult(Set.of(PREDICATE_BRANCH + "@role=" + role));
    }

    /**
     * Lo que el resultado deja para {@code replaceConditionalWithPolymorphism}: un predicado que el código de tipo ya
     * tenía ({@code temprano() { return etapa < 2; }}) queda en el rol de estado, y cada caso lo contesta con una
     * constante; la rama que lo usa pasa a ser {@code TYPE_DISPATCH/FLAG_BRANCH}. No bloquea esta escritura, solo para
     * las banderas del rol de estado generado ({@code stateRoleName}, D-146); viaja como señal y {@code validateSession}
     * la exige saldada (D-140). La pertenencia escrita en el consumidor ({@code estado == A || estado == B}) no pasa a
     * predicado: se traslada tal cual.
     */
    private static final String PREDICATE_BRANCH = "TYPE_DISPATCH/FLAG_BRANCH";

    /** El plan del refactoring, o {@link RejectedException} con todos los impedimentos. */
    StatePlan analyze(DomainSnapshot snapshot) {
        TypeDeclaration<?> ownerType = ownerType(snapshot);
        VariableDeclarator stateVariable = stateField(ownerType);
        ClassName codeName = codeType(snapshot, ownerType, stateVariable);
        TypeDeclaration<?> codeType = snapshot.inspect(codeName, declared -> declared).orElseThrow();
        String qualifiedCode = snapshot.qualifiedNameOf(codeName).orElseThrow();
        PackageName codePackage = new PackageName(qualifiedCode.substring(0, Math.max(0,
                qualifiedCode.length() - codeName.toString().length() - 1)));

        List<Rejection> rejections = new ArrayList<>();
        List<String> constants;
        String codeField;
        Map<String, Long> codes;
        if (codeType instanceof EnumDeclaration enumeration) {
            EnumCases enumCases = EnumCases.of(enumeration);
            constants = enumCases.constants();
            codeField = "";
            codes = enumCases.codes();
        } else {
            TypeCodeShape shape = TypeCodeShape.of(codeType).orElseThrow();
            constants = shape.constants();
            codeField = shape.codeField();
            codes = codes(shape, rejections);
        }
        ParsedResponsibility roleResponsibility = responsibilities(codeType, constants, rejections);
        if (!role.equals(codeName) && snapshot.contains(role)) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + role + " ya existe en el dominio.")
                    .withSubcode("CLASS_EXISTS")
                    .withEvidence(Map.of("class", role.toString()))
                    .requiring("Elegir otro stateRoleName, o el nombre del propio código de tipo (" + codeName + ")."));
        }
        StateNames names = new StateNames(constants, requestedNames());
        Set<String> domainClasses = new LinkedHashSet<>();
        snapshot.classNames().forEach(name -> domainClasses.add(name.toString()));
        List<Map<String, Object>> nameProblems = names.problems(domainClasses, codeName.toString(), role.toString(),
                snapshot.ruleSettings());
        if (!nameProblems.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, nameProblems.size() + " nombre(s) de implementador no"
                            + " sirven: " + nameProblems.getFirst().get("derived") + " " + nameProblems.getFirst().get("problem")
                            + ".")
                    .withSubcode("STATE_NAME")
                    .withEvidence(Map.of("items", nameProblems))
                    .requiring("Reenviar con states[].name para cada constante listada: un sustantivo del dominio que nombre"
                            + " el estado, sin sufijos ni prefijos.")
                    .notValid("agregar un sufijo o un número para esquivar el choque", "repetir el nombre del rol"));
        }

        Residue residue = new Residue();
        typeCodeMembers(codeType, constants, residue);
        Map<String, MethodDeclaration> readers = new LinkedHashMap<>();
        List<MethodDeclaration> receiverMethods = new ArrayList<>();
        for (MethodDeclaration method : codeType.getMethods()) {
            if (method.isStatic() || !method.isPublic() || EQUALITY_PROTOCOL.contains(signature(method))
                    || TEXT_PROTOCOL.contains(signature(method)) || method.getBody().isEmpty()) {
                continue;
            }
            if (readsCodeOfAnother(method, codeField)) {
                readers.put(method.getNameAsString(), method);
            } else {
                receiverMethods.add(method);
            }
        }
        OrdinalCases cases = new OrdinalCases(codeName.toString(), codeField, codes, readers);
        Set<String> fields = instanceFields(ownerType);
        Map<String, Type> fieldTypes = fieldTypes(ownerType);
        List<MethodDeclaration> ownerMethods = ownerType.getMethods().stream()
                .filter(method -> !method.isStatic() && method.getBody().isPresent()
                        && dependsOnCase(method, codeName.toString(), constants, readers.keySet()))
                .toList();
        Set<String> roleSelectors = new LinkedHashSet<>();
        receiverMethods.forEach(method -> roleSelectors.add(method.getNameAsString()));
        List<String> movedSelectors = ownerMethods.stream().map(MethodDeclaration::getNameAsString).toList();
        collisions(codeName, roleSelectors, movedSelectors, residue);
        roleSelectors.addAll(movedSelectors);

        CodeParameters parameters = new CodeParameters(snapshot, codeName);
        Map<String, Type> codeFields = fieldTypes(codeType);
        Map<MethodDeclaration, Map<String, BlockStmt>> receiverBodies = new LinkedHashMap<>();
        for (MethodDeclaration method : receiverMethods) {
            Map<String, BlockStmt> bodies = new LinkedHashMap<>();
            for (String constant : cases.cases()) {
                BlockStmt body = new CaseSpecializer(cases.insideType(constant, localNames(method)))
                        .specialize(method.getBody().orElseThrow());
                residue.scan(body, cases, CodePositions.inSpecializedBody(cases, roleSelectors, null,
                        returnsType(method, codeName), parameters.in(method, codeFields, domainClasses, body), body), true,
                        codeName + "." + method.getNameAsString(), constant);
                bodies.put(constant, body);
            }
            receiverBodies.put(method, bodies);
        }
        List<MovedMessage> moved = new ArrayList<>();
        for (MethodDeclaration method : ownerMethods) {
            boolean shadowed = localNames(method).contains(field);
            Map<String, BlockStmt> bodies = new LinkedHashMap<>();
            for (String constant : cases.cases()) {
                BlockStmt body = new CaseSpecializer(cases.inOwner(constant, field, shadowed ? Set.of(field) : Set.of()))
                        .specialize(method.getBody().orElseThrow());
                residue.scan(body, cases, CodePositions.inSpecializedBody(cases, roleSelectors, shadowed ? null : field,
                        returnsType(method, codeName), parameters.in(method, fieldTypes, domainClasses, body), body), false,
                        owner + "." + method.getNameAsString(), constant);
                bodies.put(constant, body);
            }
            TranslatableShape translatable = TranslatableShape.of(method, owner.toString(), bodies, field, fields, residue);
            moved.add(new MovedMessage(method, translatable, fieldTypes, field, shadowed));
        }
        new CodeUses(codeName, qualifiedCode, codeField, Set.copyOf(constants), readers.keySet(),
                roleSelectors, field).scan(snapshot, ownerMethods, receiverMethods, residue);
        rejections.addAll(residue.asRejections(StateReplacementRequest::requiredFor));

        List<String> outside = snapshot.outsideUsesOf(codeName, readers.keySet());
        if (!outside.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay código fuera del paquete de dominio que usa el"
                            + " código de tipo " + codeName + " (" + String.join(", ", outside) + "): el servidor no lo"
                            + " escribe, y dejaría de compilar o cambiaría de significado (la igualdad de los estados es otra).")
                    .withSubcode("EXTERNAL_USE")
                    .withEvidence(Map.of("items", outside.stream().map(site -> (Object) Map.of("site", site)).toList()))
                    .requiring("Un humano adapta esos fuentes (las constantes pasan a new Estado(), el tipo al rol): pedirlo"
                            + " con escalate.")
                    .notValid("borrar o editar los tests por fuera del protocolo"));
        }
        if (!rejections.isEmpty()) {
            throw new RejectedException(rejections);
        }
        Map<String, ParsedResponsibility> stateResponsibilities = new LinkedHashMap<>();
        states.forEach(state -> state.responsibility().ifPresent(text -> stateResponsibilities.put(state.constant(), text)));
        StatePlan plan = new StatePlan(codeName, codePackage, role, roleResponsibility, cases, names,
                stateResponsibilities, receiverBodies, moved, owner, mentioning(snapshot, codeName),
                imports(codeType, ownerType));
        List<Rejection> contract = plan.verify(snapshot);
        if (!contract.isEmpty()) {
            throw new RejectedException(contract);
        }
        return plan;
    }

    /** Si el método devuelve exactamente el código de tipo. */
    private static boolean returnsType(MethodDeclaration method, ClassName codeName) {
        return method.getType().isClassOrInterfaceType()
                && method.getType().asClassOrInterfaceType().getNameAsString().equals(codeName.toString())
                && method.getType().asClassOrInterfaceType().getTypeArguments().isEmpty();
    }

    /** {@code CLASS_NOT_FOUND} o {@code NOT_A_CLASS}. */
    private TypeDeclaration<?> ownerType(DomainSnapshot snapshot) {
        Optional<TypeDeclaration<?>> found = snapshot.inspect(owner, declared -> declared);
        if (found.isEmpty()) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el"
                            + " dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir class: la clase que guarda el código de tipo en un campo."));
        }
        if (!(found.get() instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no es una clase.")
                    .withSubcode("NOT_A_CLASS")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir class: la clase que guarda el código de tipo en un campo."));
        }
        return found.get();
    }

    /** {@code FIELD_IS_NOT_THE_CODE}: el campo no existe o es estático. */
    private VariableDeclarator stateField(TypeDeclaration<?> ownerType) {
        return ownerType.getFields().stream().filter(declaration -> !declaration.isStatic())
                .flatMap(declaration -> declaration.getVariables().stream())
                .filter(variable -> variable.getNameAsString().equals(field)).findFirst()
                .orElseThrow(() -> notTheCode(ownerType, "no tiene un campo de instancia '" + field + "'"));
    }

    /**
     * El código de tipo del campo, o el rechazo de forma: {@code FIELD_IS_NOT_THE_CODE}, {@code NOT_A_TYPE_CODE} o
     * {@code UNSUPPORTED_CODE_FORM} (formas B, C y D de 9b.3).
     */
    private ClassName codeType(DomainSnapshot snapshot, TypeDeclaration<?> ownerType, VariableDeclarator state) {
        Type type = state.getType();
        if (INTEGRAL_OR_TEXT.contains(type.asString())) {
            long constants = ownerType.getFields().stream().filter(declaration -> declaration.isStatic()
                    && declaration.isFinal()).flatMap(declaration -> declaration.getVariables().stream())
                    .filter(variable -> variable.getType().asString().equals(type.asString())).count();
            if (constants >= 2) {
                throw unsupported("el campo es un " + type + " del dueño con constantes (forma C)", type.asString());
            }
            throw notTheCode(ownerType, "el campo '" + field + "' es un " + type + ", no un código de tipo del dominio");
        }
        if (!type.isClassOrInterfaceType() || type.asClassOrInterfaceType().getScope().isPresent()
                || type.asClassOrInterfaceType().getTypeArguments().isPresent()) {
            throw notTheCode(ownerType, "el tipo del campo '" + field + "' es " + type + ", no un código de tipo");
        }
        ClassName name;
        try {
            name = new ClassName(type.asClassOrInterfaceType().getNameAsString());
        } catch (IllegalArgumentException e) {
            throw notTheCode(ownerType, "el tipo del campo '" + field + "' es " + type + ", no un código de tipo");
        }
        if (!snapshot.contains(name)) {
            throw notTheCode(ownerType, "el tipo del campo '" + field + "' (" + type + ") no es una clase del dominio");
        }
        TypeDeclaration<?> declared = snapshot.inspect(name, found -> found).orElseThrow();
        if (declared instanceof EnumDeclaration enumeration) {
            Optional<String> why = EnumCases.whyNot(enumeration);
            if (why.isPresent()) {
                throw unsupported(name + " es un enum que no es un código de tipo sin datos (forma B): " + why.get(),
                        name.toString());
            }
            return name;
        }
        if (TypeCodeShape.of(declared).isPresent()) {
            return name;
        }
        if (isTextCode(declared)) {
            throw unsupported(name + " es un código de tipo con un String (forma D, E-009): no se convierte; su cadena de"
                    + " comparaciones la rechaza TYPE_DISPATCH y la salida es un rol con un implementador por caso", name.toString());
        }
        String why = TypeCodeShape.whyNot(declared).orElse("no se reconoce su forma");
        throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, name + " no es un código de tipo: " + why
                        + ". Un código de tipo es un value object cuyo único dato es un entero de valores cerrados (sus"
                        + " constantes) que se compara consigo mismo o con un literal.")
                .withSubcode("NOT_A_TYPE_CODE")
                .withEvidence(Map.of("class", owner.toString(), "field", field, "type", name.toString(), "why", why))
                .requiring("Si las constantes solo difieren en datos, no hay nada que reemplazar. Si los casos tienen"
                        + " comportamiento propio, el patrón State se escribe con defineRole y addImplementor."));
    }

    private static boolean isTextCode(TypeDeclaration<?> declared) {
        if (new DeclaredStereotype(declared).stereotype() != Stereotype.VALUE_OBJECT) {
            return false;
        }
        List<VariableDeclarator> state = declared.getFields().stream().filter(found -> !found.isStatic())
                .flatMap(found -> found.getVariables().stream()).toList();
        long constants = declared.getFields().stream().filter(found -> found.isStatic() && found.isFinal())
                .flatMap(found -> found.getVariables().stream())
                .filter(variable -> variable.getInitializer().filter(Expression::isObjectCreationExpr)
                        .map(creation -> creation.asObjectCreationExpr().getType().getNameAsString()
                                .equals(declared.getNameAsString())).orElse(false)).count();
        return state.size() == 1 && state.getFirst().getType().asString().endsWith("String") && constants >= 2;
    }

    private RejectedException notTheCode(TypeDeclaration<?> ownerType, String what) {
        List<String> candidates = ownerType.getFields().stream().filter(declaration -> !declaration.isStatic())
                .flatMap(declaration -> declaration.getVariables().stream())
                .map(variable -> variable.getNameAsString() + ": " + variable.getTypeAsString()).toList();
        return new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " " + what + ".")
                .withSubcode("FIELD_IS_NOT_THE_CODE")
                .withEvidence(Map.of("class", owner.toString(), "field", field, "fields", candidates))
                .requiring("Corregir field: el campo de " + owner + " cuyo tipo declarado es exactamente el código de tipo."
                        + " Si el código está en una colección u otra forma, pedir revisión humana con escalate."));
    }

    private RejectedException unsupported(String what, String type) {
        return new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "replaceTypeCodeWithState no admite esta"
                        + " forma de código de tipo: " + what + ".")
                .withSubcode("UNSUPPORTED_CODE_FORM")
                .withEvidence(Map.of("class", owner.toString(), "field", field, "type", type))
                .requiring("El patrón State a mano (defineRole, defineConcept por estado, addImplementor y el estado"
                        + " interno reasignable); quitar el código original requiere escalate."));
    }

    /** El código de cada constante, plegado; {@code DUPLICATE_CODE} si dos comparten código. */
    private Map<String, Long> codes(TypeCodeShape shape, List<Rejection> rejections) {
        Map<String, Long> codes = new LinkedHashMap<>();
        CaseSpecializer folding = new CaseSpecializer(expression -> Optional.empty());
        for (Map.Entry<String, Expression> constant : shape.constantArguments().entrySet()) {
            Optional<Long> code = ConstantFolding.integralValue(folding.specialize(constant.getValue()));
            if (code.isEmpty()) {
                throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "El código de la constante "
                                + constant.getKey() + " (" + constant.getValue() + ") no es un literal entero.")
                        .withSubcode("NOT_A_TYPE_CODE")
                        .withEvidence(Map.of("constant", constant.getKey(), "code", constant.getValue().toString()))
                        .requiring("Pedir revisión humana con escalate."));
            }
            codes.put(constant.getKey(), code.get());
        }
        Map<Long, List<String>> byCode = new LinkedHashMap<>();
        codes.forEach((constant, code) -> byCode.computeIfAbsent(code, unused -> new ArrayList<>()).add(constant));
        byCode.forEach((code, constants) -> {
            if (constants.size() > 1) {
                rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Las constantes " + String.join(", ", constants)
                                + " tienen el mismo código (" + code + "): son el mismo caso con dos nombres.")
                        .withSubcode("DUPLICATE_CODE")
                        .withEvidence(Map.of("code", code, "constants", constants))
                        .requiring("El cambio está en el propio código de tipo: pedir revisión humana con escalate."));
            }
        });
        return codes;
    }

    /** La responsabilidad del rol; {@code MISSING_RESPONSIBILITY} y {@code UNKNOWN_STATE} van a los rechazos. */
    private ParsedResponsibility responsibilities(TypeDeclaration<?> codeType, List<String> constants,
            List<Rejection> rejections) {
        Optional<ParsedResponsibility> roleText = responsibility.or(() -> codeType.getJavadoc()
                .map(javadoc -> javadoc.getDescription().toText().strip()).filter(text -> !text.isBlank())
                .flatMap(this::parsedOrEmpty));
        List<Object> missing = new ArrayList<>();
        if (roleText.isEmpty()) {
            missing.add(Map.of("for", role.toString()));
        }
        Set<String> answered = new LinkedHashSet<>();
        states.forEach(state -> state.responsibility().ifPresent(text -> answered.add(state.constant())));
        constants.stream().filter(constant -> !answered.contains(constant))
                .forEach(constant -> missing.add(Map.of("for", constant)));
        if (!missing.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Faltan responsabilidades: el rol y cada estado son"
                            + " clases nuevas y su Javadoc es obligatorio; el servidor no inventa texto de relleno.")
                    .withSubcode("MISSING_RESPONSIBILITY")
                    .withEvidence(Map.of("items", missing))
                    .requiring("Reenviar con responsibility (la del rol, si el código de tipo no tiene Javadoc) y con"
                            + " states[] = {constant, responsibility} para cada constante listada."));
        }
        List<String> unknown = states.stream().map(RequestedState::constant)
                .filter(constant -> !constants.contains(constant)).toList();
        if (!unknown.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "states nombra constantes que el código de tipo no tiene: "
                            + String.join(", ", unknown) + ".")
                    .withSubcode("UNKNOWN_STATE")
                    .withEvidence(Map.of("items", unknown, "constants", constants))
                    .requiring("Dar en states solo las constantes del código de tipo: " + constants + "."));
        }
        return roleText.orElse(null);
    }

    private Optional<ParsedResponsibility> parsedOrEmpty(String text) {
        try {
            return Optional.of(parser.responsibility("responsibility", text));
        } catch (RejectedException e) {
            return Optional.empty();
        }
    }

    private Map<String, String> requestedNames() {
        Map<String, String> names = new LinkedHashMap<>();
        states.forEach(state -> state.name().ifPresent(name -> names.put(state.constant(), name.toString())));
        return names;
    }

    /** Los miembros del código de tipo que el refactoring no traslada. */
    private static void typeCodeMembers(TypeDeclaration<?> codeType, List<String> constants, Residue residue) {
        String type = codeType.getNameAsString();
        for (BodyDeclaration<?> member : codeType.getMembers()) {
            if (member instanceof FieldDeclaration declared && declared.isStatic()) {
                declared.getVariables().stream().filter(variable -> !constants.contains(variable.getNameAsString()))
                        .forEach(variable -> residue.add("STATIC_MEMBER", type + "." + variable.getNameAsString(), "",
                                variable.toString(), "el código de tipo tiene estáticos además de sus constantes"));
            } else if (member instanceof MethodDeclaration method && method.isStatic()) {
                residue.add("STATIC_MEMBER", type + "." + method.getNameAsString(), "", method.getDeclarationAsString(),
                        "el código de tipo tiene métodos estáticos");
            } else if (member instanceof TypeDeclaration<?> nested) {
                residue.add("STATIC_MEMBER", type + "." + nested.getNameAsString(), "", nested.getNameAsString(),
                        "el código de tipo declara tipos anidados");
            } else if (member instanceof InitializerDeclaration initializer) {
                residue.add("STATIC_MEMBER", type, "", initializer.isStatic() ? "static { ... }" : "{ ... }",
                        "el código de tipo tiene bloques de inicialización");
            } else if (member instanceof MethodDeclaration method && TEXT_PROTOCOL.contains(signature(method))) {
                residue.add("TEXT_OF_THE_CODE", type + "." + method.getNameAsString(), "", method.getDeclarationAsString(),
                        "el código de tipo define su texto o su orden");
            } else if (member instanceof MethodDeclaration method && !method.isPublic()
                    && !EQUALITY_PROTOCOL.contains(signature(method))) {
                residue.add("NON_PUBLIC_MEMBER", type + "." + method.getNameAsString(), "", method.getDeclarationAsString(),
                        "el código de tipo tiene métodos que no son públicos");
            }
        }
        Map<String, Integer> overloads = new LinkedHashMap<>();
        codeType.getMethods().stream().filter(method -> !method.isStatic())
                .forEach(method -> overloads.merge(method.getNameAsString(), 1, Integer::sum));
        overloads.forEach((selector, count) -> {
            if (count > 1) {
                residue.add("SELECTOR_COLLISION", type + "." + selector, "", selector, "el código de tipo sobrecarga el"
                        + " selector: un rol no sobrecarga (D-094)");
            }
        });
    }

    private static void collisions(ClassName codeName, Set<String> roleSelectors, List<String> movedSelectors,
            Residue residue) {
        Set<String> seen = new LinkedHashSet<>();
        for (String selector : movedSelectors) {
            if (roleSelectors.contains(selector) || !seen.add(selector)) {
                residue.add("SELECTOR_COLLISION", codeName + "." + selector, "", selector, "el método del dueño que se"
                        + " traslada choca con otro mensaje del rol");
            }
        }
    }

    /** Si el método lee el código de otra instancia ({@code siguiente.etapa}): no pasa al rol (tercera fuente). */
    private static boolean readsCodeOfAnother(MethodDeclaration method, String code) {
        return !method.findAll(FieldAccessExpr.class, access -> access.getNameAsString().equals(code)
                && !(access.getScope() instanceof ThisExpr)).isEmpty();
    }

    /**
     * Si el método del dueño prueba el caso del campo de estado ({@code estado == Tipo.X}, {@code estado.equals(Tipo.X)},
     * {@code Objects.equals}) o le envía un mensaje que lee el código de su argumento: se traslada al rol.
     */
    private boolean dependsOnCase(MethodDeclaration method, String codeName, List<String> constants, Set<String> readers) {
        boolean shadowed = localNames(method).contains(field);
        Predicate<Expression> state = expression -> !shadowed && expression instanceof NameExpr name
                && name.getNameAsString().equals(field) || expression instanceof FieldAccessExpr access
                        && access.getScope() instanceof ThisExpr && access.getNameAsString().equals(field);
        Predicate<Expression> constant = expression -> expression instanceof FieldAccessExpr access
                && access.getScope().toString().equals(codeName) && constants.contains(access.getNameAsString());
        for (Node node : method.findAll(Node.class, found -> found instanceof SwitchStmt || found instanceof SwitchExpr)) {
            Expression selector = node instanceof SwitchStmt statement ? statement.getSelector()
                    : ((SwitchExpr) node).getSelector();
            if (state.test(selector)) {
                return true;
            }
        }
        for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
            if ((binary.getOperator() == BinaryExpr.Operator.EQUALS || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS)
                    && (state.test(binary.getLeft()) && constant.test(binary.getRight())
                            || constant.test(binary.getLeft()) && state.test(binary.getRight()))) {
                return true;
            }
        }
        for (MethodCallExpr call : method.findAll(MethodCallExpr.class)) {
            Optional<Expression> scope = call.getScope();
            if (call.getNameAsString().equals("equals") && call.getArguments().size() == 1 && scope.isPresent()
                    && (state.test(scope.get()) && constant.test(call.getArgument(0))
                            || constant.test(scope.get()) && state.test(call.getArgument(0)))) {
                return true;
            }
            if (call.getNameAsString().equals("equals") && call.getArguments().size() == 2
                    && (state.test(call.getArgument(0)) && constant.test(call.getArgument(1))
                            || constant.test(call.getArgument(0)) && state.test(call.getArgument(1)))) {
                return true;
            }
            if (readers.contains(call.getNameAsString()) && scope.filter(state).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> instanceFields(TypeDeclaration<?> type) {
        Set<String> fields = new LinkedHashSet<>();
        type.getFields().stream().filter(declaration -> !declaration.isStatic())
                .forEach(declaration -> declaration.getVariables().forEach(variable -> fields.add(variable.getNameAsString())));
        return fields;
    }

    private static Map<String, Type> fieldTypes(TypeDeclaration<?> type) {
        Map<String, Type> types = new LinkedHashMap<>();
        type.getFields().forEach(declaration -> declaration.getVariables()
                .forEach(variable -> types.put(variable.getNameAsString(), variable.getType())));
        return types;
    }

    /** Los nombres que declara el método: parámetros, locales, de lambda y de patrón. */
    private static Set<String> localNames(MethodDeclaration method) {
        Set<String> names = new LinkedHashSet<>();
        method.getParameters().forEach(parameter -> names.add(parameter.getNameAsString()));
        method.findAll(VariableDeclarator.class).forEach(variable -> names.add(variable.getNameAsString()));
        method.getBody().ifPresent(body -> body.findAll(Parameter.class).forEach(parameter -> names.add(parameter.getNameAsString())));
        method.findAll(TypePatternExpr.class).forEach(pattern -> names.add(pattern.getNameAsString()));
        return names;
    }

    private static String signature(MethodDeclaration method) {
        return method.getNameAsString() + "/" + method.getParameters().size();
    }

    /** Las clases del dominio (menos el código) que nombran el código de tipo: se reescriben. */
    private static List<ClassName> mentioning(DomainSnapshot snapshot, ClassName code) {
        return snapshot.classNames().stream().filter(name -> !name.equals(code))
                .filter(name -> snapshot.inspect(name, type -> type.findCompilationUnit().orElseThrow()
                        .findFirst(Node.class, node -> node instanceof ClassOrInterfaceType type2
                                && type2.getNameAsString().equals(code.toString())
                                || node instanceof NameExpr name2 && name2.getNameAsString().equals(code.toString()))
                        .isPresent()).orElse(false))
                .toList();
    }

    private static List<ImportDeclaration> imports(TypeDeclaration<?> codeType,
            TypeDeclaration<?> ownerType) {
        List<ImportDeclaration> imports = new ArrayList<>();
        for (TypeDeclaration<?> type : List.of(codeType, ownerType)) {
            type.findCompilationUnit().ifPresent(unit -> unit.getImports().stream().filter(found -> !found.isStatic())
                    .forEach(imports::add));
        }
        return imports;
    }

    private static String requiredFor(String subcode) {
        return switch (subcode) {
            case "CASE_COMPARISON" -> "Sacar la comparación entre casos de las clases que se pueden tocar (por ejemplo, quitar"
                    + " con removeMethod el método que pregunta en qué caso está, como estaEn) y reintentar. Si la"
                    + " comparación está en el propio código de tipo o fuera del dominio, pedir revisión humana con escalate.";
            case "CODE_OF_ANOTHER_INSTANCE" -> "Que cada emisor le pase una constante al método que lee el código de su"
                    + " argumento (estado = estado.avanzarA(EstadoEnvio.RETIRADO)), desde el campo de estado del dueño, como"
                    + " lado derecho entero de una asignación, expresión de un return o sentencia; o quitar el emisor con"
                    + " removeMethod. Si el impedimento está en el propio código de tipo, escalate.";
            case "CODE_TESTED_OUTSIDE_OWNER" -> "La prueba de caso solo se traslada si está en el dueño y sobre su campo:"
                    + " quitar con removeMethod el método que prueba el caso de otra cosa, o pedir revisión humana con"
                    + " escalate.";
            case "TEXT_OF_THE_CODE" -> "Quitar con removeMethod el método que usa el texto o el orden del código; si está en"
                    + " el propio código de tipo, pedir revisión humana con escalate.";
            case "OWNER_STATE_IN_BRANCH" -> "Que el método del dueño quede en una forma trasladable: de valor (ningún caso"
                    + " asigna campos) o de transición (void, y la única asignación es al campo de estado, al final); si no"
                    + " se puede con las operaciones del protocolo, escalate.";
            case "STATIC_IMPORT" -> "El import estático de un miembro del código de tipo no se puede quitar con las"
                    + " operaciones del protocolo: pedir con escalate que un humano lo reemplace por la constante calificada"
                    + " (Estado.C) y reintentar.";
            case "SELECTOR_COLLISION" -> "Quitar con removeMethod el método del dueño que choca, o pedir revisión humana con"
                    + " escalate si el choque está en el propio código de tipo.";
            default -> "El cambio está en el propio código de tipo, que no se puede tocar con deuda: pedir revisión humana"
                    + " con escalate.";
        };
    }
}
