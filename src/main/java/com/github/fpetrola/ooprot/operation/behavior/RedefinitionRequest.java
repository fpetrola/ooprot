package com.github.fpetrola.ooprot.operation.behavior;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.ParsedBody;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DebtConfinement;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Lo que pidió el agente con {@code redefineMessage} (D-156 a D-158): la clase, el método ({@code selector} o
 * {@code selector/aridad}), el cuerpo nuevo, la intención ({@code refactor} o {@code change}), la razón (obligatoria con
 * {@code change}) y, solo con {@code change}, la responsabilidad nueva de la clase (P-36, provisoria).
 */
final class RedefinitionRequest {

    static final String REFACTOR = "refactor";
    static final String CHANGE = "change";

    /** Los métodos de {@code Object} que el servidor genera en un value object: no se redefinen. */
    private static final Set<String> GENERATED = Set.of("equals/1", "hashCode/0", "toString/0");

    private static final String NOTICE = "el servidor no ejecuta el dominio: corré los tests del proyecto.";

    private final ClassName owner;
    private final Selector selector;
    private final OptionalInt arity;
    private final ParsedBody body;
    private final String intent;
    private final Optional<String> reason;
    private final Optional<ParsedResponsibility> responsibility;

    private RedefinitionRequest(ClassName owner, Selector selector, OptionalInt arity, ParsedBody body, String intent,
            Optional<String> reason, Optional<ParsedResponsibility> responsibility) {
        this.owner = owner;
        this.selector = selector;
        this.arity = arity;
        this.body = body;
        this.intent = intent;
        this.reason = reason;
        this.responsibility = responsibility;
    }

    static RedefinitionRequest from(OperationRequest request, SnippetParser parser) {
        ClassName owner = parser.className("class", request.requiredText("class"));
        String method = request.requiredText("method").strip();
        int slash = method.indexOf('/');
        Selector selector = parser.selector("method", slash < 0 ? method : method.substring(0, slash));
        OptionalInt arity = slash < 0 ? OptionalInt.empty() : arityOf(request.pathOf("method"), method.substring(slash + 1));
        ParsedBody body = parser.body(request.pathOf("body"), request.requiredText("body"));
        String intent = request.requiredText("intent").strip();
        if (!intent.equals(REFACTOR) && !intent.equals(CHANGE)) {
            throw invalid(request.pathOf("intent"), intent, "refactor (el comportamiento no cambia) o change (cambia, con"
                    + " reason)");
        }
        Optional<String> reason = request.text("reason").map(String::strip).filter(text -> !text.isEmpty());
        Optional<String> responsibilityText = request.text("responsibility");
        if (responsibilityText.isPresent() && intent.equals(REFACTOR)) {
            throw invalid(request.pathOf("responsibility"), responsibilityText.get(), "sin responsibility: con intent"
                    + " refactor la responsabilidad no cambia (solo un change puede cambiarla)");
        }
        return new RedefinitionRequest(owner, selector, arity, body, intent, reason,
                responsibilityText.map(text -> parser.responsibility(request.pathOf("responsibility"), text)));
    }

    private static OptionalInt arityOf(String argument, String text) {
        if (!text.matches("\\d{1,3}")) {
            throw invalid(argument, text, "selector o selector/aridad, con la aridad un entero >= 0 (por ejemplo"
                    + " decode/1)");
        }
        return OptionalInt.of(Integer.parseInt(text));
    }

    private static RejectedException invalid(String argument, String value, String expected) {
        return new RejectedException(Rejection.of(RuleId.INVALID_INPUT,
                        "El argumento '" + argument + "' no es válido: se esperaba " + expected + ".")
                .withEvidence(Map.of("argument", argument, "value", value, "expected", expected))
                .requiring("Corregir '" + argument + "': " + expected + "."));
    }

    /** {@code CLASS_NOT_FOUND}. */
    Optional<Rejection> verifyOwner(DomainSnapshot snapshot) {
        return snapshot.contains(owner) ? Optional.empty()
                : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el dominio.")
                        .withSubcode("CLASS_NOT_FOUND")
                        .withEvidence(Map.of("class", owner.toString()))
                        .requiring("Corregir el nombre de la clase."));
    }

    /** {@code METHOD_NOT_FOUND} u {@code OVERLOADED_SELECTOR}, como en {@code removeMethod}. */
    Optional<Rejection> verifyMethod(DomainSnapshot snapshot) {
        List<Integer> arities = snapshot.inspect(owner, type -> type.getMethodsByName(selector.toString()).stream()
                .map(method -> method.getParameters().size()).sorted().toList()).orElse(List.of());
        if (arities.isEmpty() || arity.isPresent() && !arities.contains(arity.getAsInt())) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no tiene un método '" + selector + "'"
                            + (arity.isPresent() ? " con " + arity.getAsInt() + " parámetro(s)" : "") + ".")
                    .withSubcode("METHOD_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString(), "member", selector.toString(), "arities", arities))
                    .requiring("Corregir el selector o la aridad (readSource muestra los métodos de la clase); un mensaje"
                            + " nuevo se agrega con defineMessage."));
        }
        if (arities.size() > 1 && arity.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El selector '" + selector + "' de " + owner
                            + " está sobrecargado: falta la aridad para saber cuál redefinir.")
                    .withSubcode("OVERLOADED_SELECTOR")
                    .withEvidence(Map.of("class", owner.toString(), "member", selector.toString(), "arities", arities))
                    .requiring("Reenviar redefineMessage con method: " + selector + "/N, con N una de " + arities + "."));
        }
        return Optional.empty();
    }

    /** {@code ABSTRACT_MESSAGE}: un mensaje sin cuerpo (de un rol) se redefine en cada implementador. */
    Optional<Rejection> verifyHasBody(DomainSnapshot snapshot) {
        boolean abstractMessage = snapshot.inspect(owner, type -> chosen(type).map(method -> method.getBody().isEmpty())
                .orElse(false)).orElse(false);
        return abstractMessage ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "'" + member(snapshot) + "' de "
                        + owner + " es un mensaje sin cuerpo: cada implementador tiene el suyo.")
                .withSubcode("ABSTRACT_MESSAGE")
                .withEvidence(Map.of("class", owner.toString(), "member", member(snapshot)))
                .requiring("Redefinir el mensaje en cada clase que cumple el rol (redefineMessage en cada una).")
                .notValid("agregarle un cuerpo por defecto al rol")) : Optional.empty();
    }

    /** {@code GENERATED_MEMBER}: {@code equals}, {@code hashCode} o {@code toString} de un value object. */
    Optional<Rejection> verifyNotGenerated(DomainSnapshot snapshot) {
        boolean valueObject = snapshot.inspect(owner, type -> new DeclaredStereotype(type).stereotype()
                == Stereotype.VALUE_OBJECT).orElse(false);
        String member = member(snapshot);
        return valueObject && GENERATED.contains(member) ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "'"
                        + member + "' de " + owner + " es la igualdad por valor que genera el servidor: no se redefine.")
                .withSubcode("GENERATED_MEMBER")
                .withEvidence(Map.of("class", owner.toString(), "member", member))
                .requiring("Si la igualdad del value object tiene que cambiar, pedir revisión humana con escalate."))
                : Optional.empty();
    }

    /** {@code SAME_BODY}: el cuerpo nuevo, en forma canónica, es el que ya tiene. */
    Optional<Rejection> verifyNewBody(DomainSnapshot snapshot) {
        boolean same = snapshot.inspect(owner, type -> chosen(type).flatMap(MethodDeclaration::getBody)
                .map(body::sameAs).orElse(false)).orElse(false);
        return same ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El cuerpo nuevo de '" + member(snapshot)
                        + "' es igual al que ya tiene: no hay nada que redefinir.")
                .withSubcode("SAME_BODY")
                .withEvidence(Map.of("class", owner.toString(), "member", member(snapshot)))
                .requiring("Mandar el cuerpo que reemplaza al actual, o no redefinir.")) : Optional.empty();
    }

    /** {@code MISSING_REASON}: un cambio de comportamiento tiene que decir por qué. */
    Optional<Rejection> verifyReason() {
        return intent.equals(CHANGE) && reason.isEmpty() ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED,
                        "intent: change cambia el comportamiento del dominio y no trae reason.")
                .withSubcode("MISSING_REASON")
                .withEvidence(Map.of("class", owner.toString(), "member", selector.toString()))
                .requiring("Reenviar con reason: qué comportamiento cambia y por qué (queda en la bitácora y en"
                        + " behaviorChanges de validateSession).")) : Optional.empty();
    }

    /**
     * El cuerpo nuevo en su lugar (y, con {@code change}, la responsabilidad nueva). La deuda anterior de la clase queda
     * confinada al método (D-156); la respuesta y la bitácora llevan la {@code redefinition} (D-158) y {@code next},
     * lo que quedó sin emisores.
     */
    ChangeSet transform(DomainSnapshot snapshot) {
        String member = member(snapshot);
        String previous = snapshot.inspect(owner, type -> chosen(type).flatMap(MethodDeclaration::getBody)
                .map(ParsedBody::canonical).orElse("")).orElse("");
        Set<String> previousCalls = snapshot.inspect(owner, type -> chosen(type).map(RedefinitionRequest::callsIn)
                .orElse(Set.of())).orElse(Set.of());
        ChangeSet edit = snapshot.edit(owner, type -> {
            chosen(type).ifPresent(body::installAsBodyOf);
            responsibility.ifPresent(text -> text.installAsJavadocOf(type));
        });
        DomainSnapshot after = snapshot.apply(edit);
        String current = after.inspect(owner, type -> chosen(type).flatMap(MethodDeclaration::getBody)
                .map(ParsedBody::canonical).orElse("")).orElse("");
        Set<String> currentCalls = after.inspect(owner, type -> chosen(type).map(RedefinitionRequest::callsIn)
                .orElse(Set.of())).orElse(Set.of());
        Set<String> dropped = new LinkedHashSet<>(previousCalls);
        dropped.removeAll(currentCalls);
        String qualified = snapshot.qualifiedNameOf(owner).orElse(owner.toString());
        return edit.confiningDebtTo(new DebtConfinement(qualified, member))
                .reporting("redefinition", redefinition(member, previous, current))
                .withNext(unsent(snapshot, after, dropped));
    }

    private Map<String, Object> redefinition(String member, String previous, String current) {
        Map<String, Object> redefinition = new LinkedHashMap<>();
        redefinition.put("class", owner.toString());
        redefinition.put("method", member);
        redefinition.put("intent", intent);
        reason.ifPresent(text -> redefinition.put("reason", text));
        responsibility.ifPresent(text -> redefinition.put("responsibility", text.toString()));
        redefinition.put("notice", intent.equals(REFACTOR)
                ? "intent: refactor es una declaración no verificada, no una prueba de equivalencia: " + NOTICE
                : "intent: change queda registrado como cambio de comportamiento (validateSession lo lista en"
                        + " behaviorChanges): " + NOTICE);
        redefinition.put("previousBody", previous);
        redefinition.put("body", current);
        return redefinition;
    }

    /**
     * Los métodos del dominio que el cuerpo anterior enviaba, el nuevo no, y que quedaron sin ningún emisor (en el
     * dominio ni fuera de él): sugerencia de {@code removeMethod}. Solo los que tenían emisores resueltos antes y no
     * cumplen un rol ni redefinen un supertipo; ante la duda, no se sugiere.
     */
    private List<Map<String, Object>> unsent(DomainSnapshot before, DomainSnapshot after, Set<String> dropped) {
        List<Map<String, Object>> next = new ArrayList<>();
        for (String name : dropped) {
            Selector dropping = new Selector(name);
            for (ClassName candidate : before.classNames()) {
                if (removable(before, candidate, name) && !sites(before, candidate, dropping).isEmpty()
                        && sites(after, candidate, dropping).isEmpty()) {
                    next.add(Map.of("operation", "removeMethod", "class", candidate.toString(), "selector", name,
                            "reason", "quedó sin emisores después de redefinir " + owner + "." + selector));
                }
            }
        }
        return next;
    }

    private static List<String> sites(DomainSnapshot snapshot, ClassName receiver, Selector dropping) {
        try {
            return snapshot.sendSitesOf(receiver, dropping, OptionalInt.empty(), node -> false);
        } catch (RuntimeException e) {
            return List.of("?");
        }
    }

    private static boolean removable(DomainSnapshot snapshot, ClassName candidate, String name) {
        return snapshot.inspect(candidate, type -> {
            boolean role = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
            List<MethodDeclaration> methods = type.getMethodsByName(name);
            return !role && !methods.isEmpty()
                    && methods.stream().noneMatch(method -> method.getAnnotationByName("Override").isPresent())
                    && implementedNames(type).stream().noneMatch(roleName -> declaredBy(snapshot, roleName, name));
        }).orElse(false);
    }

    private static boolean declaredBy(DomainSnapshot snapshot, String typeName, String name) {
        try {
            ClassName role = new ClassName(typeName);
            return !snapshot.contains(role) || snapshot.inspect(role, type -> !type.getMethodsByName(name).isEmpty())
                    .orElse(true);
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static List<String> implementedNames(TypeDeclaration<?> type) {
        return type instanceof NodeWithImplements<?> implementing
                ? implementing.getImplementedTypes().stream().map(ClassOrInterfaceType::getNameAsString).toList()
                : List.of();
    }

    private static Set<String> callsIn(MethodDeclaration method) {
        Set<String> calls = new LinkedHashSet<>();
        method.getBody().ifPresent(body -> {
            body.findAll(MethodCallExpr.class).forEach(call -> calls.add(call.getNameAsString()));
            body.findAll(MethodReferenceExpr.class).forEach(reference -> calls.add(reference.getIdentifier()));
        });
        return calls;
    }

    private String member(DomainSnapshot snapshot) {
        return selector + "/" + parameterCount(snapshot);
    }

    private int parameterCount(DomainSnapshot snapshot) {
        return arity.orElseGet(() -> snapshot.inspect(owner, type -> type.getMethodsByName(selector.toString()).stream()
                .findFirst().map(method -> method.getParameters().size()).orElse(0)).orElse(0));
    }

    private Optional<MethodDeclaration> chosen(TypeDeclaration<?> type) {
        int parameters = arity.orElseGet(() -> type.getMethodsByName(selector.toString()).stream().findFirst()
                .map(method -> method.getParameters().size()).orElse(0));
        return type.getMethodsByName(selector.toString()).stream()
                .filter(method -> method.getParameters().size() == parameters).findFirst();
    }
}
