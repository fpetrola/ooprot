package com.github.fpetrola.ooprot.operation.modeling;

import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.operation.Precondition;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * {@code addCollaborator} (Fase 4): agrega un colaborador {@code private final} a un concepto y reescribe los
 * {@code new Clase(...)} que lo construyen con el argumento que el agente dio para cada dueño. El tipo lo
 * juzga {@code PRIMITIVE_COLLABORATOR}; los argumentos, javac.
 */
public final class AddCollaborator implements WriteOperation<CollaboratorRequest> {

    private static final OperationId NAME = new OperationId("addCollaborator");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase destino: un concepto.")
            .withRequiredText("name", "Nombre del campo.")
            .withRequiredText("type", "Tipo del dominio, java.time.* o colección de ellos.")
            .withOptionalTextMap("constructorArgs", "Argumento para cada punto de llamada {dueño: expresión}; la clave es"
                    + " la clase (o el archivo) que contiene el new.")
            .withOptionalFlag("internal", "Estado propio, sin parámetro de constructor.")
            .withOptionalText("initial", "Solo con internal sobre un tipo del dominio: Tipo.CONSTANTE o new Tipo(literales).");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Agrega un colaborador a una clase y reescribe los new Clase(...) que la construyen.",
                PARAMETERS);
    }

    @Override
    public CollaboratorRequest parse(OperationRequest request, SnippetParser parser) {
        return CollaboratorRequest.from(request, parser);
    }

    @Override
    public List<Precondition<CollaboratorRequest>> preconditions() {
        return List.of((collaborator, snapshot) -> collaborator.verifyOwner(snapshot),
                (collaborator, snapshot) -> collaborator.verifyCallSites(snapshot));
    }

    @Override
    public ChangeSet transform(CollaboratorRequest collaborator, DomainSnapshot snapshot) {
        return collaborator.transform(snapshot);
    }
}
