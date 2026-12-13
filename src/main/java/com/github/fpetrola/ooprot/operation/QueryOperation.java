package com.github.fpetrola.ooprot.operation;

import java.util.LinkedHashMap;
import java.util.Map;

import com.github.fpetrola.ooprot.outcome.Ok;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Una operación de solo lectura: valida la forma de los argumentos contra su {@link ParameterSpec},
 * los parsea con el {@link SnippetParser} y responde {@code ok} con los campos que calcula sobre una
 * foto del dominio. Un argumento inválido responde {@code rejected} ({@code INVALID_INPUT}). No
 * escribe nada ni agrega entradas a la bitácora, ni siquiera cuando rechaza (D-039).
 *
 * @param <I> lo que pidió el agente, ya parseado
 */
public abstract class QueryOperation<I> implements Operation {

    private final OperationId name;
    private final String description;
    private final ParameterSpec parameters;

    protected QueryOperation(OperationId name, String description, ParameterSpec parameters) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
    }

    @Override
    public final boolean answersTo(OperationId candidate) {
        return name.equals(candidate);
    }

    @Override
    public final <T> T describeOn(OperationDescriber<T> describer) {
        return describer.describe(name, description, parameters);
    }

    @Override
    public final Outcome execute(Workspace workspace, OperationRequest request) {
        try {
            parameters.validate(request);
            I intent = parse(request, workspace.snippetParser());
            Map<String, Object> answer = answer(intent, workspace.snapshot());
            if (reportsSession()) {
                answer = new LinkedHashMap<>(answer);
                answer.put("session", workspace.journal().session().status());
            }
            return new Ok(name, answer);
        } catch (RejectedException e) {
            return e.outcomeFor(name);
        }
    }

    /** Convierte los argumentos (ya validados en forma) en la intención; un fragmento inválido rechaza. */
    protected abstract I parse(OperationRequest request, SnippetParser parser);

    /** Los campos propios de la respuesta {@code ok}. Para rechazar, lanza {@link RejectedException}. */
    protected abstract Map<String, Object> answer(I intent, DomainSnapshot snapshot);

    /** Si la respuesta agrega el estado de la sesión ({@code session}, D-086). */
    protected boolean reportsSession() {
        return false;
    }
}
