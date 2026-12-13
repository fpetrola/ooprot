package com.github.fpetrola.ooprot.operation.polymorphism;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.model.ClassName;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.modeling.MessageBlueprint;
import com.github.fpetrola.ooprot.operation.modeling.NewClass;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedResponsibility;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

/**
 * El rol que pidió el agente con {@code defineRole}: una interfaz pública con su responsabilidad en el Javadoc (como un
 * concepto, D-094) y las firmas de sus mensajes, sin cuerpos ni métodos {@code default} o estáticos: el comportamiento
 * lo pone cada implementador ({@code addImplementor}). Si se pidió como puerto, tiene que estar aprobado en
 * {@code roles.approvedPorts}.
 */
final class RoleBlueprint {

    /** El rechazo de un puerto que no está en {@code roles.approvedPorts}. */
    static final RuleId PORT_NOT_APPROVED = new RuleId("PORT_NOT_APPROVED");

    /** Lo que un mensaje de rol sin parámetros sí puede devolver además de un tipo del dominio: una pregunta o nada. */
    private static final Set<String> ANSWERS = Set.of("void", "boolean", "Boolean", "java.lang.Boolean");

    private final NewClass target;
    private final ParsedResponsibility responsibility;
    private final List<MessageBlueprint> messages;
    private final boolean port;

    private RoleBlueprint(NewClass target, ParsedResponsibility responsibility, List<MessageBlueprint> messages,
            boolean port) {
        this.target = target;
        this.responsibility = responsibility;
        this.messages = List.copyOf(messages);
        this.port = port;
    }

    static RoleBlueprint from(OperationRequest request, SnippetParser parser) {
        List<OperationRequest> requested = request.objects("messages");
        if (requested.isEmpty()) {
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "Un rol sin mensajes es un marcador: no dice qué"
                            + " saben hacer los objetos que lo cumplen.")
                    .withSubcode("MARKER_ROLE")
                    .withEvidence(Map.of("argument", "messages", "value", "[]", "expected", "al menos un mensaje"))
                    .requiring("Declarar en messages lo que el rol sabe hacer (al menos un mensaje); si solo hace falta"
                            + " agrupar clases, no es un rol: cada una conserva su comportamiento.")
                    .notValid("un mensaje que no hace nada (vacío, que devuelve true) para que el rol no quede vacío",
                            "marcar las clases con un rol para preguntar después si lo cumplen"));
        }
        List<MessageBlueprint> messages = MessageBlueprint.distinctSelectors(requested.stream()
                .map(message -> MessageBlueprint.roleMessage(message, parser)).toList(), "messages");
        return new RoleBlueprint(NewClass.from(request, parser),
                parser.responsibility("responsibility", request.requiredText("responsibility")), messages,
                request.flag("port"));
    }

    Optional<Rejection> verifyTarget(DomainSnapshot snapshot) {
        return target.verify(snapshot);
    }

    /** {@code PORT_NOT_APPROVED}: se pidió un puerto que la config protegida no aprueba. */
    Optional<Rejection> verifyPort(DomainSnapshot snapshot) {
        if (!port || snapshot.isApprovedPort(target.name())) {
            return Optional.empty();
        }
        return Optional.of(Rejection.of(PORT_NOT_APPROVED, "El rol " + target.name() + " se pidió como puerto, pero no está"
                        + " aprobado en roles.approvedPorts de la config protegida.")
                .withEvidence(Map.of("role", target.name().toString(), "approvedPorts", snapshot.approvedPorts()))
                .requiring("Un puerto (un rol hacia el exterior, con su implementación fuera del dominio) lo aprueba un"
                        + " humano en roles.approvedPorts: pedirlo con escalate. Si el rol es del dominio, crearlo sin port y"
                        + " darle al menos dos implementadores (addImplementor).")
                .notValid("crearlo sin port y dejarlo con un solo implementador (SINGLE_IMPLEMENTOR_ROLE al cerrar la"
                                + " sesión)", "editar la config protegida"));
    }

    /**
     * {@code ROLE_ACCESSOR}: un mensaje sin parámetros que devuelve un dato y no un objeto del dominio
     * ({@code String nombre()}, {@code int codigo()}, {@code Optional<String> etiqueta()}, {@code LocalDate vence()}).
     * No pide comportamiento: cada implementador lo contestaría con su dato y quien lo llama decidiría por él (E-106).
     * El tipo se mira por su forma (E-110, D-103), no por el texto: solo pasan {@code void}, {@code boolean} (también
     * envuelto: la bandera de tipo la señala {@code TYPE_FLAG}) y un tipo simple del dominio sin argumentos de tipo
     * (un value object, otro rol o el mismo rol: la transición de State). Un nombre calificado, un genérico, un
     * contenedor, un {@code Optional} o un arreglo son datos sueltos. Un puerto aprobado queda afuera: habla con el
     * exterior ({@code Instant ahora()}).
     */
    Optional<Rejection> verifyNoAccessors(DomainSnapshot snapshot) {
        if (snapshot.isApprovedPort(target.name())) {
            return Optional.empty();
        }
        return messages.stream().filter(message -> !message.hasParameters()
                        && isLooseData(message.declaration().getType(), snapshot))
                .findFirst()
                .map(message -> Rejection.of(RuleId.PRECONDITION_FAILED, "El mensaje '" + message.selector() + "' del rol "
                                + target.name() + " no recibe nada y devuelve un " + message.returnTypeName()
                                + ": es un dato de cada implementador, no un comportamiento.")
                        .withSubcode("ROLE_ACCESSOR")
                        .withEvidence(Map.of("role", target.name().toString(), "member", message.toString(),
                                "returnType", message.returnTypeName()))
                        .requiring("Declarar en el rol lo que quien iba a leer el dato necesita que se haga (tell, don't ask):"
                                + " un mensaje que reciba lo necesario y haga el trabajo en cada implementador.")
                        .notValid("devolver el dato envuelto en un value object sin comportamiento, un Optional, una"
                                        + " colección o un arreglo",
                                "un código, un nombre o un número por implementador para decidir afuera",
                                "agregar un parámetro que no se usa"));
    }

    private boolean isLooseData(com.github.javaparser.ast.type.Type type, DomainSnapshot snapshot) {
        if (ANSWERS.contains(type.asString())) {
            return false;
        }
        if (!type.isClassOrInterfaceType()) {
            return true;
        }
        var classType = type.asClassOrInterfaceType();
        if (classType.getScope().isPresent() || classType.getTypeArguments().isPresent()) {
            return true;
        }
        String name = classType.getNameAsString();
        return !name.equals(target.name().toString()) && !snapshot.contains(new ClassName(name));
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return target.createRole(snapshot, this::shape);
    }

    private void shape(ClassOrInterfaceDeclaration role) {
        responsibility.installAsJavadocOf(role);
        messages.forEach(message -> message.addTo(role));
    }
}
