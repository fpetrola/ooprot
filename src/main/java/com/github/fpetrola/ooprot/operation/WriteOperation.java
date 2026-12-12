package com.github.fpetrola.ooprot.operation;

import java.util.List;

import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;

/**
 * Una operación que modifica el dominio. No escribe por sí misma: aporta al pipeline de escritura
 * cómo leer sus argumentos, sus precondiciones y su transformación (de foto a {@link ChangeSet}).
 * El pipeline hace el resto, así ninguna operación puede saltear reglas, compilación ni bitácora.
 *
 * @param <I> lo que pidió el agente, ya parseado (la "intención" de la operación)
 */
public interface WriteOperation<I> {

    boolean answersTo(OperationId name);

    <T> T describeOn(OperationDescriber<T> describer);

    /**
     * Convierte los argumentos (ya validados en forma contra el {@link ParameterSpec}) en la intención,
     * parseando cada fragmento con el {@link SnippetParser}. Un fragmento inválido rechaza con
     * {@code INVALID_INPUT}.
     */
    I parse(OperationRequest request, SnippetParser parser);

    /** Las precondiciones propias de la operación, en el orden en que se verifican. */
    List<Precondition<I>> preconditions();

    /** Los cambios que produce la intención sobre la foto. La foto no cambia. */
    ChangeSet transform(I intent, DomainSnapshot snapshot);
}
