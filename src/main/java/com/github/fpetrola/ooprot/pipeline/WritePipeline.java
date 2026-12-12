package com.github.fpetrola.ooprot.pipeline;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.operation.WritePublisher;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * El pipeline de escritura: guarda, parseo, precondición, transformación, reglas, compilación y
 * escritura atómica con bitácora. Si una etapa rechaza, no se escribe nada. Las escrituras se
 * ejecutan de a una (D-007); cada etapa se mide.
 */
public final class WritePipeline implements WritePublisher {

    private final List<Stage> stages;
    private final Clock clock;
    private final ReentrantLock writeLock = new ReentrantLock(true);

    /** El pipeline con las reglas del perfil del workspace (D-047). */
    public WritePipeline(InMemoryCompiler compiler, RuleSet rules) {
        this(compiler, rules, Clock.systemUTC());
    }

    WritePipeline(InMemoryCompiler compiler, RuleSet rules, Clock clock) {
        this(List.of(new GuardStage(), new ParameterParsingStage(), new PreconditionStage(),
                new TransformationStage(), new RuleStage(rules), new CompilationStage(compiler), new CommitStage()), clock);
    }

    /** Con otras etapas, para probar cómo responde el pipeline cuando una falla. */
    WritePipeline(List<Stage> stages, Clock clock) {
        this.stages = List.copyOf(stages);
        this.clock = clock;
    }

    @Override
    public <I> Operation publish(WriteOperation<I> write) {
        return new PipelinedOperation<>(write, this);
    }

    public <I> Outcome run(WriteOperation<I> operation, Workspace workspace, OperationRequest request) {
        writeLock.lock();
        try {
            return operation.describeOn((name, description, parameters) ->
                    new OperationContext<>(operation, name, parameters, workspace, request, clock.instant()).runThrough(stages));
        } finally {
            writeLock.unlock();
        }
    }
}
