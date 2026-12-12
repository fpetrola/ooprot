package com.github.fpetrola.ooprot.operation.behavior;

import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.operation.modeling.MessageBlueprint;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;

/** Lo que pidió el agente con {@code defineMessage}: la clase destino y el mensaje, ya parseado. */
final class MessageRequest {

    private final ClassName owner;
    private final MessageBlueprint message;

    MessageRequest(ClassName owner, MessageBlueprint message) {
        this.owner = owner;
        this.message = message;
    }

    /** {@code CLASS_NOT_FOUND} o {@code NOT_A_CLASS}: la clase existe y no es un rol (interfaz). */
    Optional<Rejection> verifyOwner(DomainSnapshot snapshot) {
        if (!snapshot.contains(owner)) {
            return Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, "La clase " + owner + " no está en el dominio.")
                    .withSubcode("CLASS_NOT_FOUND")
                    .withEvidence(Map.of("class", owner.toString()))
                    .requiring("Crear la clase antes (defineConcept o defineValueObject) o corregir el nombre."));
        }
        boolean role = snapshot.inspect(owner, type -> type instanceof ClassOrInterfaceDeclaration declaration
                && declaration.isInterface()).orElse(false);
        return role ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " es un rol (interfaz): sus mensajes se"
                        + " declaran al definir el rol.")
                .withSubcode("NOT_A_CLASS")
                .withEvidence(Map.of("class", owner.toString()))
                .requiring("Agregar el mensaje a cada clase que cumple el rol (defineMessage en cada una).")) : Optional.empty();
    }

    /** {@code MESSAGE_EXISTS}: ya hay un método con el mismo selector y la misma cantidad de parámetros. */
    Optional<Rejection> verifyNewMessage(DomainSnapshot snapshot) {
        boolean exists = snapshot.inspect(owner, message::collidesWithOneIn).orElse(false);
        return exists ? Optional.of(Rejection.of(RuleId.PRECONDITION_FAILED, owner + " ya responde '" + message
                        + "'.")
                .withSubcode("MESSAGE_EXISTS")
                .withEvidence(Map.of("class", owner.toString(), "member", message.toString()))
                .requiring("Elegir otro selector que diga lo que hace el mensaje nuevo, o usar el que ya existe.")
                .notValid("Agregar un parámetro que no se usa para cambiar la aridad.")) : Optional.empty();
    }

    /** {@code ACCESSOR}: el mensaje, puesto en la clase tal como está, sería un getter o un setter. */
    Optional<Rejection> verifyNotAccessor(DomainSnapshot snapshot) {
        return snapshot.inspect(owner, type -> message.accessorIn(type)).flatMap(rejection -> rejection);
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return snapshot.edit(owner, message::addTo);
    }
}
