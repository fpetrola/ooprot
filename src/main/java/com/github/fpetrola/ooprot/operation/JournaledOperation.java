package com.github.fpetrola.ooprot.operation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fpetrola.ooprot.audit.JournalEntry;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.ServerFault;
import com.github.fpetrola.ooprot.outcome.Timings;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Una operación que no escribe código pero cuenta en la bitácora (Fase 5): las de control ({@code validateSession},
 * {@code escalate}) y los refactorings no disponibles. Valida la forma de los argumentos contra su
 * {@link ParameterSpec}, hace su trabajo y agrega una línea a {@code .oop-protocol/audit.jsonl} con el resultado,
 * sea {@code ok}, {@code applied}, {@code rejected} o {@code error}, con el mismo {@code opId} que ve el cliente.
 */
public abstract class JournaledOperation implements Operation {

    private static final Logger LOGGER = LoggerFactory.getLogger(JournaledOperation.class);

    private final OperationId name;
    private final String description;
    private final ParameterSpec parameters;
    private final Clock clock;

    protected JournaledOperation(OperationId name, String description, ParameterSpec parameters, Clock clock) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
        this.clock = clock;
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
        UUID executionId = UUID.randomUUID();
        Instant startedAt = clock.instant();
        long start = System.nanoTime();
        Outcome outcome;
        try {
            parameters.validate(request);
            outcome = perform(workspace, request, new Execution(name, executionId, startedAt));
        } catch (RejectedException e) {
            outcome = e.outcomeFor(name);
        } catch (RuntimeException e) {
            LOGGER.error("Falla interna en {} (opId {})", name, executionId, e);
            outcome = ServerFault.journaled(name, executionId, e);
        }
        Timings timings = Timings.none().with("control", Duration.ofNanos(System.nanoTime() - start));
        workspace.journal().append(new JournalEntry(executionId, startedAt, request.asJsonObject(), outcome, timings));
        return outcome;
    }

    /**
     * El trabajo propio de la operación, con los argumentos ya validados en forma. Para rechazar, lanza
     * {@link RejectedException}.
     */
    protected abstract Outcome perform(Workspace workspace, OperationRequest request, Execution execution);

    /** La ejecución en curso: el nombre de la operación, su {@code opId} y el instante en que empezó. */
    public record Execution(OperationId operation, UUID id, Instant startedAt) {
    }
}
