package com.github.fpetrola.ooprot.pipeline;

import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationDescriber;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.WriteOperation;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.workspace.Workspace;

/**
 * Publica una {@link WriteOperation} como {@link Operation} del catálogo: ejecutarla es siempre
 * recorrer el {@link WritePipeline}. Es la única forma de que una escritura llegue al protocolo.
 */
public final class PipelinedOperation<I> implements Operation {

    private final WriteOperation<I> write;
    private final WritePipeline pipeline;

    public PipelinedOperation(WriteOperation<I> write, WritePipeline pipeline) {
        this.write = write;
        this.pipeline = pipeline;
    }

    @Override
    public boolean answersTo(OperationId name) {
        return write.describeOn((operationName, description, parameters) -> operationName).equals(name);
    }

    @Override
    public <T> T describeOn(OperationDescriber<T> describer) {
        return write.describeOn(describer);
    }

    @Override
    public Outcome execute(Workspace workspace, OperationRequest request) {
        return pipeline.run(write, workspace, request);
    }
}
