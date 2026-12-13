package com.github.fpetrola.ooprot.operation.polymorphism;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.modeling.MessageBlueprint;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedBody;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.Type;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;

/**
 * Lo que pidió el agente con {@code addImplementor}: el rol, la clase y un cuerpo por cada mensaje del rol que la clase
 * todavía no tiene. Un mensaje del rol que la clase ya responde con la misma firma (selector, tipos de los parámetros y
 * de retorno, público y de instancia) se adopta; uno que la clase no responde necesita su cuerpo; dar un cuerpo de más
 * es un error, como dejar uno sin dar.
 */
final class ImplementorRequest {

    private final ClassName role;
    private final ClassName implementor;
    private final Map<String, ParsedBody> bodies;

    private ImplementorRequest(ClassName role, ClassName implementor, Map<String, ParsedBody> bodies) {
        this.role = role;
        this.implementor = implementor;
        this.bodies = bodies;
    }

    static ImplementorRequest from(OperationRequest request, SnippetParser parser) {
        Map<String, ParsedBody> bodies = new LinkedHashMap<>();
        List<OperationRequest> implementations = request.objects("implementations");
        for (int i = 0; i < implementations.size(); i++) {
            OperationRequest implementation = implementations.get(i);
            String selector = parser.selector(implementation.pathOf("selector"), implementation.requiredText("selector"))
                    .toString();
            if (bodies.containsKey(selector)) {
                throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "El selector '" + selector
                                + "' tiene dos cuerpos en implementations.")
                        .withEvidence(Map.of("argument", "implementations[" + i + "]", "value", selector,
                                "expected", "un cuerpo por mensaje del rol"))
                        .requiring("Dar un solo cuerpo por mensaje del rol."));
            }
            bodies.put(selector, parser.body(implementation.pathOf("body"), implementation.requiredText("body")));
        }
        return new ImplementorRequest(parser.className("role", request.requiredText("role")),
                parser.className("class", request.requiredText("class")), bodies);
    }

    /** {@code ROLE_NOT_FOUND} o {@code NOT_A_ROLE}. */
    Optional<Rejection> verifyRole(DomainSnapshot snapshot) {
        if (!snapshot.contains(role)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "El rol " + role + " no está en el dominio.")
                    .withSubcode("ROLE_NOT_FOUND")
                    .withEvidence(Map.of("role", role.toString()))
                    .requiring("Crear el rol antes con defineRole o corregir el nombre."));
        }
        boolean isRole = snapshot.inspect(role, ImplementorRequest::isInterface).orElse(false);
        return isRole ? Optional.empty() : Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, role
                        + " no es un rol (interfaz): una clase no se implementa.")
                .withSubcode("NOT_A_ROLE")
                .withEvidence(Map.of("role", role.toString()))
                .requiring("Definir el papel común como rol con defineRole y hacer que cada clase lo cumpla con"
                        + " addImplementor.")
                .notValid("heredar de la clase concreta"));
    }

    /** {@code CLASS_NOT_FOUND}, {@code NOT_A_CLASS} o {@code ALREADY_IMPLEMENTS}. */
    Optional<Rejection> verifyImplementor(DomainSnapshot snapshot) {
        if (!snapshot.contains(implementor)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + implementor + " no está en el dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", implementor.toString()))
                    .requiring("Crear la clase antes (defineConcept o defineValueObject) o corregir el nombre."));
        }
        if (snapshot.inspect(implementor, ImplementorRequest::isInterface).orElse(false)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " es un rol: un rol no implementa otro.")
                    .withSubcode("NOT_A_CLASS")
                    .withEvidence(Map.of("class", implementor.toString()))
                    .requiring("Hacer que cada clase concreta cumpla los dos roles (addImplementor en cada una)."));
        }
        boolean already = snapshot.inspect(implementor, type -> type instanceof NodeWithImplements<?> implementing
                && implementing.getImplementedTypes().stream().anyMatch(name -> name.getNameAsString()
                        .equals(role.toString()))).orElse(false);
        return already ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " ya cumple el rol " + role + ".")
                .withSubcode("ALREADY_IMPLEMENTS")
                .withEvidence(Map.of("class", implementor.toString(), "role", role.toString()))
                .requiring("Nada que hacer: la clase ya responde los mensajes del rol.")) : Optional.empty();
    }

    /** {@code INCOMPATIBLE_METHOD}, {@code MISSING_IMPLEMENTATIONS} o {@code UNEXPECTED_IMPLEMENTATIONS}. */
    Optional<Rejection> verifyCoverage(DomainSnapshot snapshot) {
        Coverage coverage = coverageIn(snapshot);
        if (!coverage.incompatible().isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " ya tiene un método con el selector y"
                            + " la aridad de un mensaje de " + role + ", pero con otra firma (tipos, retorno o visibilidad).")
                    .withSubcode("INCOMPATIBLE_METHOD")
                    .withEvidence(Map.of("class", implementor.toString(), "role", role.toString(),
                            "items", coverage.incompatible()))
                    .requiring("Cumplir el rol con un método de la misma firma que el mensaje del rol: si el existente sobra,"
                            + " quitarlo antes con removeMethod; si no, pedir revisión humana con escalate.")
                    .notValid("cambiar la firma del rol para que coincida con una sola clase"));
        }
        List<String> missing = coverage.missing().stream().filter(message -> !bodies.containsKey(selectorOf(message)))
                .toList();
        if (!missing.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " no responde " + missing.size()
                            + " mensaje(s) de " + role + " y no vino su cuerpo en implementations.")
                    .withSubcode("MISSING_IMPLEMENTATIONS")
                    .withEvidence(Map.of("class", implementor.toString(), "role", role.toString(), "items", missing))
                    .requiring("Dar en implementations un cuerpo por cada mensaje del rol que la clase todavía no responde: "
                            + missing + ".")
                    .notValid("cuerpos vacíos o que lanzan UnsupportedOperationException para cumplir el rol"));
        }
        List<String> expected = coverage.missing().stream().map(ImplementorRequest::selectorOf).toList();
        List<String> unexpected = bodies.keySet().stream().filter(selector -> !expected.contains(selector)).toList();
        if (!unexpected.isEmpty()) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "Sobran cuerpos en implementations: no son mensajes"
                            + " de " + role + " o " + implementor + " ya los responde (se adoptan tal como están).")
                    .withSubcode("UNEXPECTED_IMPLEMENTATIONS")
                    .withEvidence(Map.of("class", implementor.toString(), "role", role.toString(), "items", unexpected))
                    .requiring("Dar cuerpo solo a los mensajes del rol que la clase todavía no responde" + (expected.isEmpty()
                            ? " (ninguno: omitir implementations)." : ": " + expected + ".")
                            + " Un mensaje nuevo que no es del rol va con defineMessage."));
        }
        return Optional.empty();
    }

    /**
     * {@code ACCESSOR} (un cuerpo que es un getter o un setter de la clase, E-034, E-108, o que devuelve tal cual un
     * parámetro del tipo propio o del rol, E-109) o {@code REFUSED_MESSAGE} (un mensaje que se "cumple" lanzando
     * {@code UnsupportedOperationException}: el implementador rechaza el rol, E-021). También mira los métodos
     * adoptados. La bandera de tipo ({@code esEfectivo() { return true; }}) ya no se rechaza acá: es la señal
     * {@code TYPE_FLAG} (D-104).
     */
    Optional<Rejection> verifyBodies(DomainSnapshot snapshot) {
        return snapshot.inspect(implementor, type -> {
            for (MethodDeclaration method : methodsFor(type, snapshot)) {
                Optional<Rejection> accessor = MessageBlueprint.accessorRejection(method, type, Set.of(role.toString()));
                if (accessor.isPresent()) {
                    return accessor;
                }
                if (refuses(method)) {
                    return Optional.of(refused(method));
                }
            }
            return Optional.<Rejection>empty();
        }).flatMap(rejection -> rejection);
    }

    /** Si el cuerpo, sin bloques anidados, es solo {@code throw new UnsupportedOperationException(...)}. */
    private static boolean refuses(MethodDeclaration method) {
        Optional<com.github.javaparser.ast.stmt.Statement> only = method.getBody().map(ImplementorRequest::onlyStatement)
                .flatMap(statement -> statement);
        return only.filter(com.github.javaparser.ast.stmt.Statement::isThrowStmt)
                .map(statement -> statement.asThrowStmt().getExpression())
                .filter(com.github.javaparser.ast.expr.Expression::isObjectCreationExpr)
                .map(expression -> expression.asObjectCreationExpr().getType().getNameAsString())
                .filter("UnsupportedOperationException"::equals).isPresent();
    }

    private static Optional<com.github.javaparser.ast.stmt.Statement> onlyStatement(
            com.github.javaparser.ast.stmt.BlockStmt block) {
        if (block.getStatements().size() != 1) {
            return Optional.empty();
        }
        com.github.javaparser.ast.stmt.Statement statement = block.getStatement(0);
        return statement.isBlockStmt() ? onlyStatement(statement.asBlockStmt()) : Optional.of(statement);
    }

    private Rejection refused(MethodDeclaration method) {
        return Rejection.of(RuleId.PRECONDITION_FAILED, implementor + " contesta el mensaje '" + method.getNameAsString()
                        + "' de " + role + " lanzando UnsupportedOperationException: no cumple el rol, lo rechaza.")
                .withSubcode("REFUSED_MESSAGE")
                .withEvidence(Map.of("class", implementor.toString(), "role", role.toString(),
                        "member", signatureOf(method)))
                .requiring("Que " + implementor + " haga lo que el rol pide a su manera. Si no puede, no cumple el rol: no"
                        + " lo agregues como implementador. Si es un estado que no admite el mensaje, que lo diga con la"
                        + " regla del dominio (IllegalStateException con el motivo).")
                .notValid("cuerpos vacíos o que lanzan UnsupportedOperationException para cumplir el rol",
                        "un segundo implementador de adorno para pasar SINGLE_IMPLEMENTOR_ROLE");
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        List<MethodDeclaration> roleMessages = roleMessages(snapshot);
        return snapshot.edit(implementor, type -> {
            ((NodeWithImplements<?>) type).addImplementedType(role.toString());
            for (MethodDeclaration message : roleMessages) {
                Optional<MethodDeclaration> adopted = adoptable(type, message);
                if (adopted.isPresent()) {
                    if (adopted.get().getAnnotationByName("Override").isEmpty()) {
                        adopted.get().addMarkerAnnotation("Override");
                    }
                } else {
                    type.addMember(implementation(message, bodies.get(selectorOf(message))));
                }
            }
        });
    }

    /** Los métodos que la clase va a tener por el rol: los adoptados tal como están y los nuevos con su cuerpo. */
    private List<MethodDeclaration> methodsFor(TypeDeclaration<?> type, DomainSnapshot snapshot) {
        List<MethodDeclaration> methods = new ArrayList<>();
        for (MethodDeclaration message : roleMessages(snapshot)) {
            Optional<MethodDeclaration> adopted = adoptable(type, message);
            if (adopted.isPresent()) {
                methods.add(adopted.get());
            } else if (bodies.containsKey(selectorOf(message))) {
                methods.add(implementation(message, bodies.get(selectorOf(message))));
            }
        }
        return methods;
    }

    private Coverage coverageIn(DomainSnapshot snapshot) {
        List<MethodDeclaration> roleMessages = roleMessages(snapshot);
        return snapshot.inspect(implementor, type -> {
            List<String> incompatible = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (MethodDeclaration message : roleMessages) {
                List<MethodDeclaration> sameArity = sameSelectorAndArity(type, message);
                if (sameArity.isEmpty()) {
                    missing.add(signatureOf(message));
                } else if (adoptable(type, message).isEmpty()) {
                    incompatible.add(signatureOf(message));
                }
            }
            return new Coverage(incompatible, missing);
        }).orElseThrow();
    }

    private List<MethodDeclaration> roleMessages(DomainSnapshot snapshot) {
        return snapshot.inspect(role, type -> type.getMethods().stream()
                .filter(method -> !method.isStatic() && !method.isDefault() && !method.isPrivate())
                .map(MethodDeclaration::clone).toList()).orElse(List.of());
    }

    private static List<MethodDeclaration> sameSelectorAndArity(TypeDeclaration<?> type, MethodDeclaration message) {
        return type.getMethodsByName(message.getNameAsString()).stream()
                .filter(method -> method.getParameters().size() == message.getParameters().size()).toList();
    }

    /** El método de la clase que ya cumple el mensaje: misma firma, público y de instancia. */
    private static Optional<MethodDeclaration> adoptable(TypeDeclaration<?> type, MethodDeclaration message) {
        return sameSelectorAndArity(type, message).stream()
                .filter(method -> method.isPublic() && !method.isStatic())
                .filter(method -> sameType(method.getType(), message.getType()))
                .filter(method -> {
                    for (int i = 0; i < message.getParameters().size(); i++) {
                        if (!sameType(method.getParameter(i).getType(), message.getParameter(i).getType())) {
                            return false;
                        }
                    }
                    return true;
                }).findFirst();
    }

    /**
     * Si dos tipos nombran lo mismo, aunque uno esté calificado ({@code java.util.List<Dinero>} y {@code List<Dinero>}):
     * se comparan por su forma, con los nombres simples, los argumentos de tipo y las dimensiones. El rol se clona sin
     * su unidad de compilación, así que no se puede resolver contra el dominio; si dos clases distintas comparten el
     * nombre simple, el {@code @Override} que agrega la operación no compila y lo rechaza javac (D-002).
     */
    private static boolean sameType(Type one, Type other) {
        if (one.isClassOrInterfaceType() && other.isClassOrInterfaceType()) {
            var first = one.asClassOrInterfaceType();
            var second = other.asClassOrInterfaceType();
            List<Type> firstArguments = first.getTypeArguments().map(List::copyOf).orElse(List.of());
            List<Type> secondArguments = second.getTypeArguments().map(List::copyOf).orElse(List.of());
            if (!first.getNameAsString().equals(second.getNameAsString())
                    || firstArguments.size() != secondArguments.size()) {
                return false;
            }
            for (int i = 0; i < firstArguments.size(); i++) {
                if (!sameType(firstArguments.get(i), secondArguments.get(i))) {
                    return false;
                }
            }
            return true;
        }
        if (one.isArrayType() && other.isArrayType()) {
            return sameType(one.asArrayType().getComponentType(), other.asArrayType().getComponentType());
        }
        return one.asString().equals(other.asString());
    }

    private static MethodDeclaration implementation(MethodDeclaration message, ParsedBody body) {
        MethodDeclaration method = message.clone();
        method.setModifiers(Modifier.Keyword.PUBLIC);
        method.addMarkerAnnotation("Override");
        method.removeJavaDocComment();
        body.installAsBodyOf(method);
        return method;
    }

    private static boolean isInterface(TypeDeclaration<?> type) {
        return type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
    }

    private static String selectorOf(String signature) {
        return signature.substring(0, signature.indexOf('/'));
    }

    private static String selectorOf(MethodDeclaration message) {
        return message.getNameAsString();
    }

    private static String signatureOf(MethodDeclaration message) {
        return message.getNameAsString() + "/" + message.getParameters().size();
    }

    /** Qué mensajes del rol la clase no responde y cuáles responde con otra firma. */
    private record Coverage(List<String> incompatible, List<String> missing) {
    }
}
