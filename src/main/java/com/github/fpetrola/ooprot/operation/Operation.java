package com.github.fpetrola.ooprot.operation;

import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.workspace.Workspace;

/** Una operación OOP del protocolo: la única forma de leer o modificar el dominio gobernado. */
public interface Operation {

    boolean answersTo(OperationId name);

    <T> T describeOn(OperationDescriber<T> describer);

    /** Si esta operación y la otra responden al mismo nombre (el catálogo no admite dos así). */
    default boolean sharesNameWith(Operation other) {
        return describeOn((name, description, parameters) -> other.answersTo(name));
    }

    /** Ejecuta la operación sobre el proyecto gobernado con los argumentos del agente. */
    Outcome execute(Workspace workspace, OperationRequest request);
}
