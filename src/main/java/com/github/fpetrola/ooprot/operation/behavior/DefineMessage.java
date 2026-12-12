package com.github.fpetrola.ooprot.operation.behavior;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.operation.modeling.MessageBlueprint;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code defineMessage} (Fase 4): agrega un mensaje (método) a una clase, un record o un enum del dominio.
 * El cuerpo pasa por todas las reglas y por javac. No existe una operación para agregar getters o setters:
 * un mensaje con forma de accesor se rechaza ({@code ACCESSOR}).
 */
public final class DefineMessage implements WriteOperation<MessageRequest> {

    private static final OperationId NAME = new OperationId("defineMessage");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase destino.")
            .withRequiredText("selector", "Verbo de negocio (no get*/set*/is*, equals, hashCode, toString).")
            .withRequiredTextOrObjectList("params", "Parámetros {name, type} o solo el tipo (puede ser []).",
                    MessageBlueprint.PARAMETER)
            .withRequiredText("returnType", "void o un tipo.")
            .withRequiredText("body", "Solo las sentencias del cuerpo.")
            .withRequiredText("visibility", "public o private.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Agrega un mensaje (método) a una clase. El cuerpo pasa por toda la validación."
                + " No existe una operación para agregar getters o setters.", PARAMETERS);
    }

    @Override
    public MessageRequest parse(OperationRequest request, SnippetParser parser) {
        return new MessageRequest(parser.className("class", request.requiredText("class")),
                MessageBlueprint.instanceMessage(request, parser));
    }

    @Override
    public List<Precondition<MessageRequest>> preconditions() {
        return List.of((message, snapshot) -> message.verifyOwner(snapshot),
                (message, snapshot) -> message.verifyNewMessage(snapshot),
                (message, snapshot) -> message.verifyNotAccessor(snapshot));
    }

    @Override
    public ChangeSet transform(MessageRequest message, DomainSnapshot snapshot) {
        return message.transform(snapshot);
    }
}
