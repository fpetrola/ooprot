package com.github.fpetrola.ooprot.operation.query;

import java.util.List;
import java.util.Map;

import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Lista los conceptos del dominio con sus responsabilidades, colaboradores, mensajes y roles.
 * Versión mínima de la Fase 0: todavia no lee el dominio y responde {@code classes: []}.
 */
public final class DescribeModel implements Operation {

    private static final OperationId NAME = new OperationId("describeModel");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withOptionalText("package", "Limita la lista a un paquete del dominio.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME,
                "Lista los conceptos del dominio, sus responsabilidades, colaboradores, mensajes y roles.",
                PARAMETERS);
    }

    @Override
    public Outcome execute(Workspace workspace, OperationRequest request) {
        return new Ok(NAME, Map.of("classes", List.of()));
    }
}
