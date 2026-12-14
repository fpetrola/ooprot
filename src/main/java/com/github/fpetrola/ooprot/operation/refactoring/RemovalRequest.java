package com.github.fpetrola.ooprot.operation.refactoring;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithExtends;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Lo que pidió el agente con {@code removeMethod}: la clase, el selector y, si hace falta, la aridad. Se borra solo un
 * método de instancia o estático que nadie envía (ni en el dominio, ni fuera de él, ni la propia clase), que no cumple
 * un mensaje de un rol que la clase implementa y que no redefine un método de un supertipo ({@code equals},
 * {@code hashCode}, {@code toString} o lo que marca {@code @Override}).
 */
final class RemovalRequest {

    /** Los métodos de {@code Object} que una clase redefine: no son mensajes propios. */
    private static final Set<String> OBJECT_METHODS = Set.of("equals/1", "hashCode/0", "toString/0", "clone/0",
            "finalize/0");

    private final ClassName owner;
    private final Selector selector;
    private final OptionalInt arity;

    private RemovalRequest(ClassName owner, Selector selector, OptionalInt arity) {
        this.owner = owner;
        this.selector = selector;
        this.arity = arity;
    }

    static RemovalRequest from(OperationRequest request, SnippetParser parser) {
        return new RemovalRequest(parser.className("class", request.requiredText("class")),
                parser.selector("selector", request.requiredText("selector")), request.count("arity"));
    }

    /** {@code CLASS_NOT_FOUND} o {@code NOT_A_CLASS}. */
    Optional<Rejection> verifyOwner(DomainSnapshot snapshot) {
        if (!snapshot.contains(owner)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Corregir el nombre de la clase."));
        }
        boolean role = snapshot.inspect(owner, type -> type instanceof ClassOrInterfaceDeclaration declaration
                && declaration.isInterface()).orElse(false);
        return role ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " es un rol: sus mensajes son el"
                        + " contrato de sus implementadores.")
                .withSubcode("NOT_A_CLASS")
                .withEvidence(Map.of("class", owner.toString()))
                .requiring("Si el rol sobra o tiene un mensaje de más, pedir revisión humana con escalate.")) : Optional.empty();
    }

    /** {@code METHOD_NOT_FOUND} o {@code INVALID_INPUT/OVERLOADED_SELECTOR}. */
    Optional<Rejection> verifyMethod(DomainSnapshot snapshot) {
        List<Integer> arities = snapshot.inspect(owner, type -> type.getMethodsByName(selector.toString()).stream()
                .map(method -> method.getParameters().size()).sorted().toList()).orElse(List.of());
        if (arities.isEmpty() || arity.isPresent() && !arities.contains(arity.getAsInt())) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " no tiene un método '" + selector + "'"
                            + (arity.isPresent() ? " con " + arity.getAsInt() + " parámetro(s)" : "") + ".")
                    .withSubcode("METHOD_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString(), "member", selector.toString(), "arities", arities))
                    .requiring("Corregir el selector o la aridad (readSource muestra los métodos de la clase)."));
        }
        if (arities.size() > 1 && arity.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.INVALID_INPUT, "El selector '" + selector + "' de " + owner
                            + " está sobrecargado: falta arity para saber cuál borrar.")
                    .withSubcode("OVERLOADED_SELECTOR")
                    .withEvidence(Map.of("class", owner.toString(), "member", selector.toString(), "arities", arities))
                    .requiring("Reenviar removeMethod con arity: una de " + arities + "."));
        }
        return Optional.empty();
    }

    /** {@code IMPLEMENTS_ROLE_MESSAGE} u {@code OVERRIDES_SUPERTYPE}. */
    Optional<Rejection> verifyNotInherited(DomainSnapshot snapshot) {
        int parameters = parameterCount(snapshot);
        String signature = selector + "/" + parameters;
        List<String> roles = snapshot.inspect(owner, type -> implementedNames(type)).orElse(List.of()).stream()
                .filter(role -> declares(snapshot, role, parameters, true)).toList();
        if (!roles.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El método '" + signature + "' de " + owner
                            + " cumple un mensaje del rol " + roles.getFirst() + ": sin él, la clase no cumple el rol.")
                    .withSubcode("IMPLEMENTS_ROLE_MESSAGE")
                    .withEvidence(Map.of("class", owner.toString(), "member", signature, "roles", roles))
                    .requiring("Un método que cumple un rol no se borra; si la clase ya no tiene que cumplir el rol, pedir"
                            + " revisión humana con escalate.")
                    .notValid("vaciar el cuerpo o hacer que lance una excepción"));
        }
        boolean overrides = OBJECT_METHODS.contains(signature)
                || snapshot.inspect(owner, type -> chosen(type, parameters)
                        .map(method -> method.getAnnotationByName("Override").isPresent()).orElse(false)).orElse(false)
                || snapshot.inspect(owner, type -> extendedNames(type)).orElse(List.of()).stream()
                        .anyMatch(parent -> declares(snapshot, parent, parameters, false));
        return overrides ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El método '" + signature + "' de " + owner
                        + " redefine un método de un supertipo: no es un mensaje propio que se pueda borrar.")
                .withSubcode("OVERRIDES_SUPERTYPE")
                .withEvidence(Map.of("class", owner.toString(), "member", signature))
                .requiring("Dejar el método; si sobra, pedir revisión humana con escalate.")) : Optional.empty();
    }

    /** {@code HAS_SENDERS}: alguien le envía el mensaje a la clase; {@code evidence.items} trae cada lugar. */
    Optional<Rejection> verifyNoSenders(DomainSnapshot snapshot) {
        int parameters = parameterCount(snapshot);
        boolean overloaded = snapshot.inspect(owner, type -> type.getMethodsByName(selector.toString()).size() > 1)
                .orElse(false);
        List<String> sites = snapshot.sendSitesOf(owner, selector, overloaded ? OptionalInt.of(parameters)
                : OptionalInt.empty(), insideRemoved(parameters));
        return sites.isEmpty() ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El método '"
                        + selector + "/" + parameters + "' de " + owner + " tiene " + sites.size() + " emisor(es).")
                .withSubcode("HAS_SENDERS")
                .withEvidence(Map.of("class", owner.toString(), "member", selector + "/" + parameters, "items", sites))
                .requiring("Sacar antes cada envío (que cada emisor le pida a su colaborador otro mensaje) o dejar el"
                        + " método. Un emisor fuera del dominio (aplicación, tests) lo cambia un humano: escalate.")
                .notValid("vaciar el cuerpo del método para que no haga nada", "cambiarle el nombre al emisor"));
    }

    /**
     * Quitar un método no agrega nada: la cadena por tipo que ya estaba en la clase ({@code TYPE_DISPATCH/
     * DISCRIMINATOR_CHAIN}) se tolera como deuda y viaja como señal (D-145). {@code validateSession} no tolera nada.
     */
    ChangeSet transform(DomainSnapshot snapshot) {
        int parameters = parameterCount(snapshot);
        return snapshot.edit(owner, type -> chosen(type, parameters).ifPresent(MethodDeclaration::remove))
                .toleratingDebt(TOLERATED_DEBT);
    }

    private static final Set<String> TOLERATED_DEBT = Set.of("TYPE_DISPATCH/DISCRIMINATOR_CHAIN");

    private int parameterCount(DomainSnapshot snapshot) {
        return arity.orElseGet(() -> snapshot.inspect(owner, type -> type.getMethodsByName(selector.toString()).stream()
                .findFirst().map(method -> method.getParameters().size()).orElse(0)).orElse(0));
    }

    private Optional<MethodDeclaration> chosen(TypeDeclaration<?> type, int parameters) {
        return type.getMethodsByName(selector.toString()).stream()
                .filter(method -> method.getParameters().size() == parameters).findFirst();
    }

    /** Si el nodo está dentro del método que se borra (su propia recursión no lo retiene). */
    private Predicate<Node> insideRemoved(int parameters) {
        return node -> node.findAncestor(MethodDeclaration.class)
                .filter(method -> method.getNameAsString().equals(selector.toString())
                        && method.getParameters().size() == parameters)
                .flatMap(method -> method.findAncestor(TypeDeclaration.class))
                .filter(type -> type.getNameAsString().equals(owner.toString()))
                .isPresent();
    }

    /** Si el tipo del dominio con ese nombre declara el selector con esa aridad (un rol: sin cuerpo propio). */
    private boolean declares(DomainSnapshot snapshot, String typeName, int parameters, boolean role) {
        ClassName name;
        try {
            name = new ClassName(typeName);
        } catch (IllegalArgumentException e) {
            return false;
        }
        return snapshot.contains(name) && snapshot.inspect(name, type -> {
            boolean isRole = type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
            return isRole == role && chosen(type, parameters).isPresent();
        }).orElse(false);
    }

    private static List<String> implementedNames(TypeDeclaration<?> type) {
        return type instanceof NodeWithImplements<?> implementing
                ? implementing.getImplementedTypes().stream().map(ClassOrInterfaceType::getNameAsString).toList()
                : List.of();
    }

    private static List<String> extendedNames(TypeDeclaration<?> type) {
        return type instanceof NodeWithExtends<?> extending
                ? extending.getExtendedTypes().stream().map(ClassOrInterfaceType::getNameAsString).toList()
                : List.of();
    }
}
