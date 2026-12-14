package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeSet;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.rules.structure.TextComparison;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.Range;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ExplicitConstructorInvocationStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;

/**
 * Lo que pidió el agente con {@code replacePrimitiveWithObject} (D-153): la clase, su campo de texto, el value object
 * (existente o nuevo) y qué selector del value object hace cada comparación ({@code operatorMapping}). {@link #analyze}
 * decide sobre la foto si el reemplazo se puede hacer entero y arma el {@link PrimitivePlan}; si no, junta todos los
 * impedimentos en un solo rechazo (falla cerrado, nada a medias).
 */
final class PrimitiveReplacementRequest {

    private static final Set<String> OPERATORS = Set.of("equals", "equalsIgnoreCase", "compareTo", "compareToIgnoreCase",
            "contentEquals", "==", "!=");
    private static final Set<String> ORDERING = Set.of("compareTo", "compareToIgnoreCase");
    private static final String NEW_FIELD = "texto";

    private final ClassName owner;
    private final String field;
    private final ClassName valueObject;
    private final Map<String, String> mapping;

    /** Un parámetro de un mensaje que pasa del texto al value object. */
    record Position(String type, String selector, int arity, int index) {
    }

    private PrimitiveReplacementRequest(ClassName owner, String field, ClassName valueObject, Map<String, String> mapping) {
        this.owner = owner;
        this.field = field;
        this.valueObject = valueObject;
        this.mapping = Map.copyOf(mapping);
    }

    static PrimitiveReplacementRequest from(OperationRequest request, SnippetParser parser) {
        Map<String, String> mapping = new LinkedHashMap<>();
        request.textMap("operatorMapping").forEach((operator, selector) -> {
            if (!OPERATORS.contains(operator)) {
                throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "'" + operator + "' no es una comparación"
                                + " que replacePrimitiveWithObject sepa trasladar.")
                        .withSubcode("INVALID_OPERATOR")
                        .withEvidence(Map.of("argument", "operatorMapping." + operator, "expected", new TreeSet<>(OPERATORS)))
                        .requiring("Reenviar operatorMapping con claves entre " + new TreeSet<>(OPERATORS) + "."));
            }
            mapping.put(operator, parser.selector("operatorMapping." + operator, selector).toString());
        });
        return new PrimitiveReplacementRequest(parser.className("class", request.requiredText("class")),
                parser.variableName("field", request.requiredText("field")).toString(),
                parser.className("valueObjectName", request.requiredText("valueObjectName")), mapping);
    }

    /** El plan del reemplazo, o {@link RejectedException} con todos los impedimentos. */
    PrimitivePlan analyze(DomainSnapshot snapshot) {
        TypeDeclaration<?> ownerType = ownerType(snapshot);
        VariableDeclarator variable = textField(ownerType);
        String qualifiedOwner = qualified(ownerType);
        Optional<TypeDeclaration<?>> existing = existingValueObject(snapshot);
        String voField = existing.map(PrimitiveReplacementRequest::wrappedField).orElse(NEW_FIELD);
        String vo = valueObject.toString();

        List<Rejection> rejections = new ArrayList<>();
        Map<ClassName, List<PrimitivePlan.Edit>> edits = new LinkedHashMap<>();
        List<PrimitivePlan.Edit> ownerEdits = new ArrayList<>();
        edits.put(owner, ownerEdits);
        ownerEdits.add(PrimitivePlan.Edit.fieldType(field, vo));
        Set<Node> covered = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        Set<String> assumptions = new LinkedHashSet<>();
        Map<String, String> generated = new LinkedHashMap<>();
        Map<String, String> generatedTypes = new LinkedHashMap<>();
        List<String> movedGuards = new ArrayList<>();
        Set<Position> converted = new LinkedHashSet<>();
        Map<Position, Integer> constructorPositions = new LinkedHashMap<>();

        if (!variable.getParentNode().map(parent -> ((FieldDeclaration) parent).isPrivate()).orElse(false)) {
            rejections.add(untranslatable(owner + "." + field, field, "el campo no es privado: otras clases lo pueden leer"));
        }
        variable.getInitializer().ifPresent(initial -> ownerEdits.add(PrimitivePlan.Edit.wrap(initial, vo)));

        // Las comparaciones del campo.
        Map<MethodDeclaration, List<TextComparison>> comparisons = new LinkedHashMap<>();
        Set<String> unmapped = new LinkedHashSet<>();
        for (MethodDeclaration method : ownerType.getMethods()) {
            if (method.isStatic() || method.getBody().isEmpty()) {
                continue;
            }
            List<TextComparison> found = TextComparison.in(ownerType, method, Set.of(field));
            if (found.isEmpty()) {
                continue;
            }
            comparisons.put(method, found);
            for (TextComparison comparison : found) {
                covered.add(comparison.node());
                String selector = mapping.get(comparison.operator());
                if (selector == null) {
                    unmapped.add(comparison.operator() + " en " + signature(method) + " (" + comparison.expression() + ")");
                    continue;
                }
                boolean ordering = ORDERING.contains(comparison.operator());
                if (existing.isPresent()) {
                    if (!declaresComparison(existing.get(), selector, ordering)) {
                        rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, vo + " no tiene un mensaje '" + selector
                                        + "(" + vo + ")' que devuelva " + (ordering ? "int" : "boolean") + " para trasladar "
                                        + comparison.operator() + ".")
                                .withSubcode("MAPPING_MISMATCH")
                                .withEvidence(Map.of("operator", comparison.operator(), "selector", selector,
                                        "valueObject", vo))
                                .requiring("Darle a " + vo + " ese mensaje con su regla de reconocimiento (defineMessage),"
                                        + " o mapear " + comparison.operator() + " a un mensaje que ya tenga."));
                    } else {
                        assumptions.add("COMPARISON_DELEGATED:" + signature(method) + ":" + comparison.expression()
                                + ":" + selector);
                    }
                } else {
                    if (!comparison.isDirect() && comparison.node().findFirst(MethodCallExpr.class,
                            call -> call.getScope().isEmpty() || call.getScope().get() instanceof ThisExpr).isPresent()) {
                        rejections.add(untranslatable(signature(method), comparison.expression(), "la comparación usa un"
                                + " método propio de " + owner + " que el value object nuevo no tiene"));
                        continue;
                    }
                    String body = PrimitivePlan.movedComparison(comparison, NEW_FIELD);
                    String previous = generated.putIfAbsent(selector, body);
                    if (previous != null && !previous.equals(body)) {
                        rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El selector '" + selector + "' haría dos"
                                        + " comparaciones distintas: " + previous + " y " + body + ".")
                                .withSubcode("MAPPING_MISMATCH")
                                .withEvidence(Map.of("selector", selector, "comparisons", List.of(previous, body)))
                                .requiring("Unificar la regla de reconocimiento antes, o crear el value object con"
                                        + " defineValueObject y mapear a sus mensajes."));
                    }
                    generatedTypes.put(selector, ordering ? "int" : "boolean");
                }
                ownerEdits.add(PrimitivePlan.Edit.comparison(comparison, selector));
                comparison.parameterIndex().ifPresent(index -> converted.add(new Position(qualifiedOwner,
                        method.getNameAsString(), method.getParameters().size(), index)));
            }
        }
        if (!unmapped.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay comparaciones del campo '" + field + "' sin un"
                            + " mensaje del value object que las haga: " + String.join("; ", unmapped) + ".")
                    .withSubcode("UNMAPPED_COMPARISON")
                    .withEvidence(Map.of("items", List.copyOf(unmapped)))
                    .requiring("Reenviar con operatorMapping: cada operador ({\"equalsIgnoreCase\": \"esLaMisma\"}) al"
                            + " mensaje de " + vo + " que recibe otro " + vo + " y encierra la regla de reconocimiento."));
        }

        // Los parámetros comparados: solo se comparan, y el mensaje no choca ni cumple un rol.
        for (Map.Entry<MethodDeclaration, List<TextComparison>> entry : comparisons.entrySet()) {
            MethodDeclaration method = entry.getKey();
            Set<Integer> indexes = new LinkedHashSet<>();
            entry.getValue().forEach(comparison -> comparison.parameterIndex().ifPresent(indexes::add));
            if (indexes.isEmpty()) {
                continue;
            }
            for (int index : indexes) {
                String parameter = method.getParameter(index).getNameAsString();
                for (NameExpr use : usesOf(method, parameter)) {
                    if (entry.getValue().stream().noneMatch(comparison -> comparison.contains(use))) {
                        rejections.add(untranslatable(signature(method), enclosingExpression(use), "el parámetro '"
                                + parameter + "' también se usa para otra cosa que compararlo con el campo"));
                    }
                }
                ownerEdits.add(PrimitivePlan.Edit.parameterType(method, parameter, vo));
            }
            if (method.getAnnotationByName("Override").isPresent()) {
                rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "El mensaje " + signature(method) + " cumple un"
                                + " mensaje de un rol o un supertipo: cambiarle el parámetro rompe el contrato.")
                        .withSubcode("ROLE_MESSAGE")
                        .withEvidence(Map.of("class", owner.toString(), "member", signature(method)))
                        .requiring("Pedir revisión humana con escalate."));
            }
            if (collides(ownerType, method, indexes, vo)) {
                rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " ya tiene un mensaje "
                                + method.getNameAsString() + " con " + vo + " en lugar del texto.")
                        .withSubcode("MESSAGE_EXISTS")
                        .withEvidence(Map.of("class", owner.toString(), "member", signature(method)))
                        .requiring("Dejar un solo mensaje: quitar el que sobra con removeMethod antes, o pedir revisión"
                                + " humana con escalate."));
            }
        }

        // Los constructores.
        Map<Integer, Integer> constructorsByArity = new LinkedHashMap<>();
        for (ConstructorDeclaration constructor : ownerType.getConstructors()) {
            constructorsByArity.merge(constructor.getParameters().size(), 1, Integer::sum);
            constructor.findAll(ExplicitConstructorInvocationStmt.class).forEach(call -> rejections.add(untranslatable(
                    owner + ".<init>/" + constructor.getParameters().size(), call.toString(), "un constructor llama a"
                            + " otro")));
            for (AssignExpr assignment : constructor.findAll(AssignExpr.class, found -> isOwnField(found.getTarget(),
                    constructor))) {
                covered.add(assignment.getTarget());
                Expression value = assignment.getValue();
                Optional<Parameter> parameter = value instanceof NameExpr name ? constructor.getParameterByName(
                        name.getNameAsString()) : Optional.empty();
                if (parameter.isEmpty() || !TextComparison.isText(parameter.get().getType())) {
                    ownerEdits.add(PrimitivePlan.Edit.wrap(value, vo));
                    assumptions.add("WRAPPED_VALUES");
                    continue;
                }
                covered.add(value);
                String name = parameter.get().getNameAsString();
                constructorPositions.put(new Position(qualifiedOwner, "<init>", constructor.getParameters().size(),
                        constructor.getParameters().indexOf(parameter.get())), constructor.getParameters().size());
                ownerEdits.add(PrimitivePlan.Edit.parameterType(constructor, name, vo));
                for (NameExpr use : usesOf(constructor, name)) {
                    if (use == value) {
                        continue;
                    }
                    Optional<IfStmt> guard = guardOf(use, name);
                    if (guard.isEmpty()) {
                        rejections.add(untranslatable(owner + ".<init>/" + constructor.getParameters().size(),
                                enclosingExpression(use), "el parámetro del constructor se usa para otra cosa que"
                                        + " guardarlo en el campo o validarlo"));
                        continue;
                    }
                    if (covered.add(guard.get())) {
                        if (existing.isPresent()) {
                            if (guaranteedBy(existing.get(), guard.get(), name, voField)) {
                                ownerEdits.add(PrimitivePlan.Edit.removal(guard.get()));
                                assumptions.add("GUARD_MOVED");
                            } else {
                                rejections.add(untranslatable(owner + ".<init>/" + constructor.getParameters().size(),
                                        guard.get().getCondition().toString(), "es una guarda sobre el texto que " + vo
                                                + " no garantiza en su constructor"));
                            }
                        } else {
                            movedGuards.add(PrimitivePlan.renamed(guard.get(), name, NEW_FIELD));
                            ownerEdits.add(PrimitivePlan.Edit.removal(guard.get()));
                            assumptions.add("GUARD_MOVED");
                        }
                    }
                }
            }
        }
        constructorPositions.keySet().forEach(position -> {
            if (constructorsByArity.getOrDefault(position.arity(), 0) > 1) {
                rejections.add(untranslatable(owner + ".<init>/" + position.arity(), owner.toString(), "hay más de un"
                        + " constructor con " + position.arity() + " parámetros"));
            }
        });

        // Los emisores en el dominio, con la propagación del tipo a los parámetros que solo pasan el texto.
        Propagation propagation = new Propagation(snapshot, converted, vo);
        propagation.expand();
        for (Map.Entry<Position, MethodDeclaration> candidate : propagation.accepted().entrySet()) {
            MethodDeclaration method = candidate.getValue();
            String parameter = method.getParameter(candidate.getKey().index()).getNameAsString();
            edits.computeIfAbsent(propagation.classOf(method), name -> new ArrayList<>())
                    .add(PrimitivePlan.Edit.parameterType(method, parameter, vo));
        }
        Set<Position> all = new LinkedHashSet<>(converted);
        all.addAll(propagation.accepted().keySet());
        rejections.addAll(propagation.unsupported());
        for (Position position : all) {
            for (Propagation.Site site : propagation.sitesOf(position)) {
                argument(site.argument(), all, propagation, existing.isPresent(), voField, vo).ifPresent(edit -> {
                    edits.computeIfAbsent(site.owner(), name -> new ArrayList<>()).add(edit);
                    if (edit.wraps()) {
                        assumptions.add("WRAPPED_VALUES");
                    }
                });
            }
        }
        for (Map.Entry<Position, Integer> position : constructorPositions.entrySet()) {
            for (Propagation.Site site : propagation.constructionsOf(owner.toString(), position.getValue(),
                    position.getKey().index())) {
                argument(site.argument(), all, propagation, existing.isPresent(), voField, vo).ifPresent(edit -> {
                    edits.computeIfAbsent(site.owner(), name -> new ArrayList<>()).add(edit);
                    if (edit.wraps()) {
                        assumptions.add("WRAPPED_VALUES");
                    }
                });
            }
        }
        // El protocolo y el resto de los usos del campo.
        for (Node use : fieldUses(ownerType)) {
            if (isCovered(use, covered)) {
                continue;
            }
            Optional<CallableDeclaration<?>> callable = use.findAncestor(CallableDeclaration.class).map(found -> found);
            String member = callable.map(found -> found instanceof MethodDeclaration method ? signature(method)
                    : owner + ".<init>/" + found.getParameters().size()).orElse(owner + "." + field);
            String signature = callable.filter(MethodDeclaration.class::isInstance)
                    .map(found -> found.getNameAsString() + "/" + found.getParameters().size()).orElse("");
            if (signature.equals("equals/1") || signature.equals("hashCode/0")) {
                if (existing.isPresent() && !declaresEquality(existing.get())) {
                    rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, vo + " no tiene igualdad por valor y "
                                    + owner + " compara o resume el campo en " + signature + ".")
                            .withSubcode("MISSING_EQUALITY")
                            .withEvidence(Map.of("valueObject", vo, "member", member))
                            .requiring("Crear " + vo + " con defineValueObject (que genera equals y hashCode) o pedir"
                                    + " revisión humana con escalate."));
                }
                continue;
            }
            if (isArgumentLeftAsIs(use) || propagation.isPassedTo(use, all)) {
                continue;
            }
            rejections.add(untranslatable(member, enclosingExpression(use), "es un uso del campo que no es comparación,"
                    + " construcción ni igualdad"));
        }

        List<String> unsupportedConstructions = snapshot.unsupportedConstructionsOf(owner);
        if (!unsupportedConstructions.isEmpty()) {
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " se construye de formas que la reescritura"
                            + " no alcanza: " + String.join(", ", unsupportedConstructions) + ".")
                    .withSubcode("UNSUPPORTED_CONSTRUCTION")
                    .withEvidence(Map.of("items", unsupportedConstructions))
                    .requiring("Pedir revisión humana con escalate."));
        }

        // Fuera del dominio.
        List<String> outside = new ArrayList<>(snapshot.constructionSitesOutsideDomain(owner));
        for (Position position : all) {
            if (!propagation.isPrivate(position)) {
                outside.addAll(snapshot.outsideSendSitesOf(position.selector(), OptionalInt.of(position.arity())));
            }
        }
        if (!outside.isEmpty()) {
            List<String> sites = List.copyOf(new LinkedHashSet<>(outside));
            rejections.add(Rejection.of(RuleId.PRECONDITION_FAILED, "Hay código fuera del paquete de dominio que construye "
                            + owner + " o le envía un mensaje que cambia de parámetro (" + String.join(", ", sites) + "):"
                            + " el servidor no lo escribe y dejaría de compilar.")
                    .withSubcode("EXTERNAL_USE")
                    .withEvidence(Map.of("items", sites.stream().map(site -> (Object) Map.of("site", site)).toList()))
                    .requiring("Un humano adapta esos fuentes (cada texto pasa a new " + vo + "(...), D-154): pedirlo con"
                            + " escalate, con la lista de lugares.")
                    .notValid("borrar o editar los tests por fuera del protocolo", "agregar un mensaje paralelo que"
                            + " reciba el texto"));
        }
        if (!rejections.isEmpty()) {
            throw new RejectedException(rejections);
        }
        Optional<PrimitivePlan.NewValueObject> created = existing.isPresent() ? Optional.empty()
                : Optional.of(new PrimitivePlan.NewValueObject(valueObject, packageOf(qualifiedOwner, owner), NEW_FIELD,
                        movedGuards, generated, generatedTypes));
        return new PrimitivePlan(owner, field, valueObject, edits, created, assumptions);
    }

    /** Lo que se hace con un argumento que llega a un parámetro que pasa al value object. */
    private Optional<PrimitivePlan.Edit> argument(Expression argument, Set<Position> all, Propagation propagation,
            boolean existing, String voField, String vo) {
        if (argument instanceof NameExpr name && propagation.isConvertedParameter(name, all)) {
            return Optional.empty();
        }
        Optional<TypeDeclaration<?>> enclosing = argument.findAncestor(TypeDeclaration.class).map(found -> found);
        String enclosingName = enclosing.map(TypeDeclaration::getNameAsString).orElse("");
        if (enclosingName.equals(owner.toString()) && refersToField(argument, field)) {
            return Optional.empty();
        }
        if (existing && enclosingName.equals(valueObject.toString()) && refersToField(argument, voField)
                && argument.findAncestor(MethodDeclaration.class).filter(MethodDeclaration::isStatic).isEmpty()) {
            return Optional.of(PrimitivePlan.Edit.self(argument));
        }
        return Optional.of(PrimitivePlan.Edit.wrap(argument, vo));
    }

    private static boolean refersToField(Expression expression, String name) {
        if (expression instanceof FieldAccessExpr access) {
            return access.getNameAsString().equals(name) && access.getScope() instanceof ThisExpr;
        }
        return expression instanceof NameExpr named && named.getNameAsString().equals(name) && !shadowed(named);
    }

    /** Si el nombre lo declara un parámetro, una local o un parámetro de lambda alrededor del uso. */
    static boolean shadowed(NameExpr name) {
        String text = name.getNameAsString();
        Optional<CallableDeclaration<?>> callable = name.findAncestor(CallableDeclaration.class).map(found -> found);
        if (callable.isPresent() && (callable.get().getParameterByName(text).isPresent()
                || !callable.get().findAll(VariableDeclarator.class, variable -> variable.getNameAsString().equals(text))
                        .isEmpty())) {
            return true;
        }
        Node current = name;
        while (current.getParentNode().isPresent()) {
            current = current.getParentNode().get();
            if (current instanceof LambdaExpr lambda && lambda.getParameters().stream()
                    .anyMatch(parameter -> parameter.getNameAsString().equals(text))) {
                return true;
            }
        }
        return false;
    }

    private boolean isOwnField(Expression target, ConstructorDeclaration constructor) {
        if (target instanceof FieldAccessExpr access) {
            return access.getScope() instanceof ThisExpr && access.getNameAsString().equals(field);
        }
        return target instanceof NameExpr name && name.getNameAsString().equals(field)
                && constructor.getParameterByName(field).isEmpty();
    }

    /** Los usos del campo en la clase: {@code campo}, {@code this.campo} y {@code otra.campo}. */
    private List<Node> fieldUses(TypeDeclaration<?> type) {
        List<Node> uses = new ArrayList<>();
        type.findAll(NameExpr.class, name -> name.getNameAsString().equals(field) && !shadowed(name)
                && !(name.getParentNode().orElse(null) instanceof FieldAccessExpr))
                .forEach(uses::add);
        type.findAll(FieldAccessExpr.class, access -> access.getNameAsString().equals(field)).forEach(uses::add);
        return uses;
    }

    private static boolean isCovered(Node use, Set<Node> covered) {
        Node current = use;
        while (true) {
            if (covered.contains(current)) {
                return true;
            }
            if (current.getParentNode().isEmpty()) {
                return false;
            }
            current = current.getParentNode().get();
        }
    }

    /** Un argumento que llega al value object tal cual: a un constructor de la clase o a un mensaje que cambia. */
    private boolean isArgumentLeftAsIs(Node use) {
        Optional<Node> parent = use.getParentNode();
        if (parent.isEmpty()) {
            return false;
        }
        if (parent.get() instanceof ObjectCreationExpr creation && creation.getType().getNameAsString()
                .equals(owner.toString()) && creation.getArguments().contains(use)) {
            return true;
        }
        return false;
    }

    private static List<NameExpr> usesOf(CallableDeclaration<?> callable, String parameter) {
        return callable.findAll(NameExpr.class, name -> name.getNameAsString().equals(parameter)
                && name.findAncestor(LambdaExpr.class).filter(lambda -> lambda.getParameters().stream()
                        .anyMatch(declared -> declared.getNameAsString().equals(parameter))).isEmpty());
    }

    /** La guarda {@code if (condición) throw ...;} que solo nombra al parámetro, si el uso está en su condición. */
    private static Optional<IfStmt> guardOf(NameExpr use, String parameter) {
        Optional<IfStmt> found = use.findAncestor(IfStmt.class);
        if (found.isEmpty() || found.get().getElseStmt().isPresent()
                || !found.get().getCondition().findAll(NameExpr.class).stream().allMatch(name -> name.getNameAsString()
                        .equals(parameter))
                || found.get().getCondition().findAll(NameExpr.class, name -> name == use).isEmpty()) {
            return Optional.empty();
        }
        Statement then = found.get().getThenStmt();
        boolean throwing = then.isThrowStmt() || then.isBlockStmt() && then.asBlockStmt().getStatements().size() == 1
                && then.asBlockStmt().getStatement(0).isThrowStmt();
        return throwing ? found : Optional.empty();
    }

    /** Si el constructor del value object ya valida lo mismo (la condición con su campo en lugar del parámetro). */
    private static boolean guaranteedBy(TypeDeclaration<?> valueObject, IfStmt guard, String parameter, String voField) {
        String expected = PrimitivePlan.renamedCondition(guard, parameter, voField);
        return valueObject.getConstructors().stream().flatMap(constructor -> constructor.findAll(IfStmt.class).stream())
                .anyMatch(candidate -> candidate.getCondition().toString().equals(expected));
    }

    private static String enclosingExpression(Node use) {
        Node current = use;
        while (current.getParentNode().isPresent() && current.getParentNode().get() instanceof Expression) {
            current = current.getParentNode().get();
        }
        return current.toString();
    }

    private Rejection untranslatable(String member, String expression, String why) {
        return Rejection.of(RuleId.PRECONDITION_FAILED, "No se puede trasladar " + expression + " en " + member + ": "
                        + why + ".")
                .withSubcode("UNTRANSLATABLE_USE")
                .withEvidence(Map.of("member", member, "expression", expression))
                .requiring("Llevar antes ese uso al value object (defineMessage en " + valueObject + ") o quitarlo, y"
                        + " reintentar; si no se puede con el protocolo, pedir revisión humana con escalate.")
                .notValid("duplicar el campo con el texto y el value object a la vez");
    }

    private static boolean collides(TypeDeclaration<?> type, MethodDeclaration method, Set<Integer> indexes, String vo) {
        List<String> changed = new ArrayList<>();
        for (int i = 0; i < method.getParameters().size(); i++) {
            changed.add(indexes.contains(i) ? vo : method.getParameter(i).getType().asString());
        }
        return type.getMethodsByName(method.getNameAsString()).stream().filter(other -> other != method)
                .anyMatch(other -> other.getParameters().stream().map(parameter -> parameter.getType().asString())
                        .toList().equals(changed));
    }

    private static boolean declaresComparison(TypeDeclaration<?> valueObject, String selector, boolean ordering) {
        return valueObject.getMethodsByName(selector).stream().anyMatch(method -> !method.isStatic()
                && method.getParameters().size() == 1
                && method.getParameter(0).getType().asString().equals(valueObject.getNameAsString())
                && method.getType().asString().equals(ordering ? "int" : "boolean"));
    }

    private static boolean declaresEquality(TypeDeclaration<?> valueObject) {
        return valueObject.getMethodsBySignature("equals", "Object").size() == 1
                && !valueObject.getMethodsByName("hashCode").stream().filter(method -> method.getParameters().isEmpty())
                        .toList().isEmpty();
    }

    private TypeDeclaration<?> ownerType(DomainSnapshot snapshot) {
        Optional<TypeDeclaration<?>> found = snapshot.inspect(owner, declared -> declared);
        if (found.isEmpty()) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el"
                            + " dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir class: la clase que guarda el texto en un campo."));
        }
        if (!(found.get() instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no es una clase.")
                    .withSubcode("NOT_A_CLASS")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir class: la clase que guarda el texto en un campo."));
        }
        if (owner.equals(valueObject)) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "El value object no puede ser la misma"
                            + " clase.")
                    .withSubcode("NOT_A_WRAPPER")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Elegir el value object que encierra el texto."));
        }
        return found.get();
    }

    private VariableDeclarator textField(TypeDeclaration<?> type) {
        VariableDeclarator variable = type.getFields().stream().filter(declaration -> !declaration.isStatic())
                .flatMap(declaration -> declaration.getVariables().stream())
                .filter(found -> found.getNameAsString().equals(field)).findFirst()
                .orElseThrow(() -> new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no tiene un"
                                + " campo de instancia '" + field + "'.")
                        .withSubcode("FIELD_NOT_FOUND")
                        .withEvidence(Map.of("class", owner.toString(), "field", field))
                        .requiring("Corregir field: el campo de texto que se reemplaza.")));
        if (!TextComparison.isText(variable.getType())) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field + "' es "
                            + variable.getType() + ": por ahora solo se reemplaza un campo de texto (D-153).")
                    .withSubcode("FIELD_NOT_TEXT")
                    .withEvidence(Map.of("class", owner.toString(), "field", field, "type", variable.getType().asString()))
                    .requiring("Para un número, crear el value object con defineValueObject y pedir el cambio del campo"
                            + " con escalate."));
        }
        return variable;
    }

    private Optional<TypeDeclaration<?>> existingValueObject(DomainSnapshot snapshot) {
        Optional<TypeDeclaration<?>> found = snapshot.inspect(valueObject, declared -> declared);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        TypeDeclaration<?> type = found.get();
        boolean wrapper = type instanceof ClassOrInterfaceDeclaration declaration && !declaration.isInterface()
                && new DeclaredStereotype(type).stereotype() == Stereotype.VALUE_OBJECT
                && TextComparison.instanceFieldCount(type) == 1 && TextComparison.textFields(type).size() == 1
                && type.getConstructors().stream().anyMatch(constructor -> constructor.getParameters().size() == 1
                        && TextComparison.isText(constructor.getParameter(0).getType()));
        if (!wrapper) {
            throw new RejectedException(Rejection.of(RuleId.PRECONDITION_FAILED, valueObject + " no es un value object que"
                            + " envuelva un solo texto.")
                    .withSubcode("NOT_A_WRAPPER")
                    .withEvidence(Map.of("valueObject", valueObject.toString()))
                    .requiring("Elegir un value object cuyo único campo sea el texto y que se construya con él, o un"
                            + " nombre nuevo para que se cree."));
        }
        return found;
    }

    private static String wrappedField(TypeDeclaration<?> type) {
        return TextComparison.textFields(type).iterator().next();
    }

    private static String signature(MethodDeclaration method) {
        return method.getNameAsString() + "/" + method.getParameters().size();
    }

    static String qualified(TypeDeclaration<?> type) {
        return type.getFullyQualifiedName().orElse(type.getNameAsString());
    }

    private static String packageOf(String qualifiedOwner, ClassName owner) {
        return qualifiedOwner.length() > owner.toString().length()
                ? qualifiedOwner.substring(0, qualifiedOwner.length() - owner.toString().length() - 1) : "";
    }

    /** Los emisores en el dominio y la propagación del tipo a los parámetros que solo pasan el texto (D-153). */
    static final class Propagation {

        record Site(ClassName owner, Expression argument) {
        }

        private final Set<Position> initial;
        private final List<TypeDeclaration<?>> types = new ArrayList<>();
        private final Map<MethodCallExpr, Optional<ResolvedMethodDeclaration>> resolved = new IdentityHashMap<>();
        private final Map<Position, MethodDeclaration> accepted = new LinkedHashMap<>();
        private final List<Rejection> unsupported = new ArrayList<>();
        private final Map<Position, MethodDeclaration> methods = new LinkedHashMap<>();

        private final String valueObject;

        Propagation(DomainSnapshot snapshot, Set<Position> initial, String valueObject) {
            this.valueObject = valueObject;
            this.initial = initial;
            for (ClassName name : snapshot.classNames()) {
                snapshot.inspect(name, declared -> declared).ifPresent(types::add);
            }
            for (TypeDeclaration<?> type : types) {
                type.findAll(MethodDeclaration.class).forEach(method -> method.findAncestor(TypeDeclaration.class)
                        .ifPresent(declaring -> {
                            for (int i = 0; i < method.getParameters().size(); i++) {
                                methods.put(new Position(qualified(declaring), method.getNameAsString(),
                                        method.getParameters().size(), i), method);
                            }
                        }));
            }
        }

        Map<Position, MethodDeclaration> accepted() {
            return accepted;
        }

        List<Rejection> unsupported() {
            return unsupported;
        }

        ClassName classOf(Node node) {
            TypeDeclaration<?> top = node.findAncestor(TypeDeclaration.class, type -> type.isTopLevelType())
                    .map(found -> (TypeDeclaration<?>) found).orElseThrow();
            return new ClassName(top.getNameAsString());
        }

        boolean isPrivate(Position position) {
            return Optional.ofNullable(methods.get(position)).map(MethodDeclaration::isPrivate).orElse(false);
        }

        /** Junta los candidatos (parámetros de texto que se pasan tal cual) y deja los que solo se pasan. */
        void expand() {
            Map<Position, MethodDeclaration> candidates = new LinkedHashMap<>();
            List<Position> queue = new ArrayList<>(initial);
            Set<Position> seen = new LinkedHashSet<>(initial);
            while (!queue.isEmpty()) {
                Position position = queue.removeFirst();
                for (Site site : sitesOf(position)) {
                    candidate(site.argument()).ifPresent(found -> {
                        if (seen.add(found.getKey())) {
                            candidates.put(found.getKey(), found.getValue());
                            queue.add(found.getKey());
                        }
                    });
                }
                String selector = position.selector();
                for (TypeDeclaration<?> type : types) {
                    type.findAll(MethodReferenceExpr.class, reference -> reference.getIdentifier().equals(selector))
                            .forEach(reference -> unsupported.add(Rejection.of(RuleId.PRECONDITION_FAILED, "La referencia "
                                            + reference + " en " + type.getNameAsString() + " no se puede reescribir.")
                                    .withSubcode("UNTRANSLATABLE_USE")
                                    .withEvidence(Map.of("member", type.getNameAsString(), "expression",
                                            reference.toString()))
                                    .requiring("Cambiar antes la referencia por una lambda, o pedir revisión humana con"
                                            + " escalate.")));
                }
            }
            boolean changed = true;
            while (changed) {
                changed = false;
                Set<Position> all = new LinkedHashSet<>(initial);
                all.addAll(candidates.keySet());
                for (var iterator = candidates.entrySet().iterator(); iterator.hasNext();) {
                    var entry = iterator.next();
                    MethodDeclaration method = entry.getValue();
                    String parameter = method.getParameter(entry.getKey().index()).getNameAsString();
                    boolean onlyPassed = usesOf(method, parameter).stream().allMatch(use -> passedTo(use, all));
                    if (!onlyPassed || collidesAfter(method, all)) {
                        iterator.remove();
                        changed = true;
                    }
                }
            }
            accepted.putAll(candidates);
        }

        private boolean collidesAfter(MethodDeclaration method, Set<Position> all) {
            Set<Integer> indexes = new LinkedHashSet<>();
            String type = method.findAncestor(TypeDeclaration.class).map(found -> qualified((TypeDeclaration<?>) found))
                    .orElse("");
            for (int i = 0; i < method.getParameters().size(); i++) {
                if (all.contains(new Position(type, method.getNameAsString(), method.getParameters().size(), i))) {
                    indexes.add(i);
                }
            }
            TypeDeclaration<?> declaring = method.findAncestor(TypeDeclaration.class).map(found -> (TypeDeclaration<?>) found)
                    .orElseThrow();
            return collides(declaring, method, indexes, valueObject);
        }

        /** Si el nodo es un argumento, en su lugar, de un envío que llega a una posición que cambia. */
        boolean isPassedTo(Node use, Set<Position> all) {
            return use instanceof NameExpr name ? passedTo(name, all) : use.getParentNode().orElse(null) instanceof MethodCallExpr
                    call && call.getArguments().contains(use) && resolve(call).map(method -> all.contains(new Position(
                            method.declaringType().getQualifiedName(), method.getName(), method.getNumberOfParams(),
                            call.getArguments().indexOf(use)))).orElse(false);
        }

        /** Si el uso es un argumento, en su lugar, de un envío que llega a una posición que cambia. */
        private boolean passedTo(NameExpr use, Set<Position> all) {
            if (!(use.getParentNode().orElse(null) instanceof MethodCallExpr call) || !call.getArguments().contains(use)) {
                return false;
            }
            int index = call.getArguments().indexOf(use);
            return resolve(call).map(method -> all.contains(new Position(method.declaringType().getQualifiedName(),
                    method.getName(), method.getNumberOfParams(), index))).orElse(false);
        }

        private Optional<Map.Entry<Position, MethodDeclaration>> candidate(Expression argument) {
            if (!(argument instanceof NameExpr name) || argument.findAncestor(LambdaExpr.class).isPresent()) {
                return Optional.empty();
            }
            Optional<MethodDeclaration> method = argument.findAncestor(MethodDeclaration.class);
            if (method.isEmpty() || method.get().getBody().isEmpty()
                    || method.get().getAnnotationByName("Override").isPresent()) {
                return Optional.empty();
            }
            Optional<Parameter> parameter = method.get().getParameterByName(name.getNameAsString());
            if (parameter.isEmpty() || !TextComparison.isText(parameter.get().getType())) {
                return Optional.empty();
            }
            TypeDeclaration<?> declaring = method.get().findAncestor(TypeDeclaration.class)
                    .map(found -> (TypeDeclaration<?>) found).orElseThrow();
            if (declaring.getMethodsByName(method.get().getNameAsString()).stream()
                    .filter(other -> other.getParameters().size() == method.get().getParameters().size()).count() > 1) {
                return Optional.empty();
            }
            return Optional.of(Map.entry(new Position(qualified(declaring), method.get().getNameAsString(),
                    method.get().getParameters().size(), method.get().getParameters().indexOf(parameter.get())),
                    method.get()));
        }

        boolean isConvertedParameter(NameExpr name, Set<Position> all) {
            if (name.findAncestor(LambdaExpr.class).isPresent()) {
                return false;
            }
            Optional<MethodDeclaration> method = name.findAncestor(MethodDeclaration.class);
            if (method.isEmpty()) {
                return false;
            }
            Optional<Parameter> parameter = method.get().getParameterByName(name.getNameAsString());
            if (parameter.isEmpty()) {
                return false;
            }
            TypeDeclaration<?> declaring = method.get().findAncestor(TypeDeclaration.class)
                    .map(found -> (TypeDeclaration<?>) found).orElseThrow();
            return all.contains(new Position(qualified(declaring), method.get().getNameAsString(),
                    method.get().getParameters().size(), method.get().getParameters().indexOf(parameter.get())));
        }

        /** Los argumentos de cada envío del dominio que llega a la posición. */
        List<Site> sitesOf(Position position) {
            List<Site> sites = new ArrayList<>();
            for (TypeDeclaration<?> type : types) {
                for (MethodCallExpr call : type.findAll(MethodCallExpr.class, found -> found.getNameAsString()
                        .equals(position.selector()) && found.getArguments().size() == position.arity())) {
                    Optional<ResolvedMethodDeclaration> method = resolve(call);
                    if (method.isPresent() && method.get().declaringType().getQualifiedName().equals(position.type())
                            && method.get().getNumberOfParams() == position.arity()) {
                        sites.add(new Site(classOf(call), call.getArgument(position.index())));
                    }
                }
            }
            return sites;
        }

        /** Los argumentos de cada construcción de la clase en el dominio, en la posición dada. */
        List<Site> constructionsOf(String owner, int arity, int index) {
            List<Site> sites = new ArrayList<>();
            for (TypeDeclaration<?> type : types) {
                type.findAll(ObjectCreationExpr.class, creation -> creation.getType().getNameAsString().equals(owner)
                                && creation.getArguments().size() == arity && creation.getAnonymousClassBody().isEmpty())
                        .forEach(creation -> sites.add(new Site(classOf(creation), creation.getArgument(index))));
            }
            return sites;
        }

        private Optional<ResolvedMethodDeclaration> resolve(MethodCallExpr call) {
            return resolved.computeIfAbsent(call, key -> {
                try {
                    return Optional.of(key.resolve());
                } catch (RuntimeException e) {
                    unsupported.add(Rejection.of(RuleId.UNRESOLVED_TYPE, "No se pudo resolver el envío " + key
                                    + ": no se sabe si llega al mensaje que cambia.")
                            .withEvidence(Map.of("expression", key.toString()))
                            .requiring("Revisar que el dominio compile; si compila, pedir revisión humana con escalate."));
                    return Optional.empty();
                }
            });
        }
    }

    static Range rangeOf(Node node) {
        return node.getRange().orElseThrow(() -> new IllegalStateException("Nodo sin posición: " + node));
    }
}
