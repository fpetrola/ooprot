package com.github.fpetrola.ooprot.pipeline;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fpetrola.ooprot.audit.JournalEntry;
import com.github.fpetrola.ooprot.audit.OperationJournal;
import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.Applied;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.ServerFault;
import com.github.fpetrola.ooprot.outcome.Timings;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * El estado de una ejecución de una operación de escritura mientras recorre el pipeline: la
 * intención parseada, la foto de partida, los cambios propuestos, la foto resultante y los tiempos.
 * Cada etapa le pide el paso que le toca; el contexto sabe hacerlo con sus colaboradores.
 */
final class OperationContext<I> {

    private static final Logger LOGGER = LoggerFactory.getLogger(OperationContext.class);

    private final WriteOperation<I> operation;
    private final OperationId operationId;
    private final Workspace workspace;
    private final OperationRequest request;
    private final OperationJournal journal;
    private final UUID executionId;
    private final Instant startedAt;

    private Timings timings = Timings.none();
    private I intent;
    private DomainSnapshot before;
    private ChangeSet changes;
    private DomainSnapshot after;

    OperationContext(WriteOperation<I> operation, Workspace workspace, OperationRequest request, Instant startedAt) {
        this.operation = operation;
        this.operationId = operation.describeOn((name, description, parameters) -> name);
        this.workspace = workspace;
        this.request = request;
        this.journal = new OperationJournal(workspace.protocolFile("audit.jsonl"));
        this.executionId = UUID.randomUUID();
        this.startedAt = startedAt;
    }

    /** Recorre las etapas en orden y devuelve el resultado. Todo rechazo o falla queda en la bitácora. */
    Outcome runThrough(List<Stage> stages) {
        try {
            stages.forEach(this::timed);
            return new Applied(operationId, changes.files(), timings);
        } catch (RejectedException e) {
            return journaled(e.outcomeFor(operationId));
        } catch (RuntimeException | StackOverflowError e) {
            LOGGER.error("Falla interna en {} (opId {})", operationId, executionId, e);
            return journaled(ServerFault.journaled(operationId, executionId, e));
        }
    }

    void parseArguments() {
        operation.describeOn((name, description, parameters) -> parameters).validate(request);
        intent = operation.parse(request, workspace.snippetParser());
    }

    void verifyPreconditions() {
        before = workspace.snapshot();
        List<Rejection> failed = operation.preconditions().stream()
                .map(precondition -> precondition.verify(intent, before))
                .flatMap(Optional::stream)
                .toList();
        if (!failed.isEmpty()) {
            throw new RejectedException(failed);
        }
    }

    void transform() {
        changes = operation.transform(intent, before);
        after = before.apply(changes);
    }

    void compileWith(InMemoryCompiler compiler) {
        compiler.compile(after).requireClean();
    }

    void commit() {
        workspace.commit(changes, () -> journal.append(entryFor(new Applied(operationId, changes.files(), timings))));
    }

    private void timed(Stage stage) {
        long start = System.nanoTime();
        try {
            stage.advance(this);
        } finally {
            timings = timings.with(stage.name(), Duration.ofNanos(System.nanoTime() - start));
        }
    }

    private Outcome journaled(Outcome outcome) {
        try {
            journal.append(entryFor(outcome));
        } catch (RuntimeException e) {
            LOGGER.error("No se pudo registrar en la bitácora el resultado de {}", operationId, e);
        }
        return outcome;
    }

    private JournalEntry entryFor(Outcome outcome) {
        return new JournalEntry(executionId, startedAt, request.asJsonObject(), outcome, timings);
    }
}
