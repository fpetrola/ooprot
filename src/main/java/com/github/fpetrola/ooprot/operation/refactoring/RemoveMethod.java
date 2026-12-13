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
 * {@code removeMethod} (Fase 9): borra un método que nadie envía y que no implementa un mensaje de rol o supertipo. Con
 * emisores, {@code PRECONDITION_FAILED/HAS_SENDERS} y {@code evidence.items} con cada lugar ({@code Clase:línea} en el
 * dominio, {@code archivo:línea} fuera de él). Un selector sobrecargado necesita {@code arity}. La clase que queda
 * pasa por las reglas y por javac como cualquier escritura (sin su único mensaje público, un concepto queda incompleto
 * hasta el cierre de la sesión).
 */
public final class RemoveMethod implements WriteOperation<RemovalRequest> {

    private static final OperationId NAME = new OperationId("removeMethod");

    private static final ParameterSpec PARAMETERS = ParameterSpec.none()
            .withRequiredText("class", "Clase que tiene el método.")
            .withRequiredText("selector", "Selector del método.")
            .withOptionalCount("arity", "Cantidad de parámetros (entero >= 0); obligatoria si el selector está"
                    + " sobrecargado.");

    @Override
    public boolean answersTo(OperationId name) {
        return NAME.equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(NAME, "Borra un método que nadie envía y que no implementa un mensaje de rol o"
                + " supertipo.", PARAMETERS);
    }

    @Override
    public RemovalRequest parse(OperationRequest request, SnippetParser parser) {
        return RemovalRequest.from(request, parser);
    }

    @Override
    public List<Precondition<RemovalRequest>> preconditions() {
        return List.of((removal, snapshot) -> removal.verifyOwner(snapshot)
                .or(() -> removal.verifyMethod(snapshot))
                .or(() -> removal.verifyNotInherited(snapshot))
                .or(() -> removal.verifyNoSenders(snapshot)));
    }

    @Override
    public ChangeSet transform(RemovalRequest removal, DomainSnapshot snapshot) {
        return removal.transform(snapshot);
    }
}
