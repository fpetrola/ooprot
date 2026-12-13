package com.github.fpetrola.ooprot.operation.refactoring;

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
 * {@code generalizeCollaborator} (Fase 9): cambia el tipo de un colaborador de la clase concreta al rol que implementa,
 * junto con el parámetro del constructor que lo asigna. Los puntos de llamada no cambian (siguen pasando la clase
 * concreta, que cumple el rol). Rechaza con {@code PRECONDITION_FAILED} si el tipo no implementa el rol o si el campo se
 * usa para algo más que enviarle mensajes del rol, con la evidencia de cada uso.
 */
public final class GeneralizeCollaborator implements WriteOperation<GeneralizationRequest> {

    private static final OperationId NAME = new OperationId("generalizeCollaborator");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el campo.")
            .withRequiredText("field", "Campo privado de instancia.")
            .withRequiredText("role", "Rol que implementa el tipo actual del campo.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Cambia el tipo de un colaborador de la clase concreta al rol que implementa. Los"
                + " puntos de llamada no cambian.", PARAMETERS);
    }

    @Override
    public GeneralizationRequest parse(OperationRequest request, SnippetParser parser) {
        return GeneralizationRequest.from(request, parser);
    }

    @Override
    public List<Precondition<GeneralizationRequest>> preconditions() {
        return List.of((generalization, snapshot) -> generalization.verifyOwner(snapshot)
                .or(() -> generalization.verifyRole(snapshot))
                .or(() -> generalization.verifyType(snapshot))
                .or(() -> generalization.verifyUses(snapshot)));
    }

    @Override
    public ChangeSet transform(GeneralizationRequest generalization, DomainSnapshot snapshot) {
        return generalization.transform(snapshot);
    }
}
