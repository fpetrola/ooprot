package com.github.fpetrola.ooprot.protocol;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.UUID;

import com.github.fpetrola.ooprot.operation.Operation;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.outcome.OperationId;
import com.github.fpetrola.ooprot.outcome.Outcome;
import com.github.fpetrola.ooprot.outcome.ResponseWriter;
import com.github.fpetrola.ooprot.outcome.ServerFault;
import com.github.fpetrola.ooprot.workspace.Workspace;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;

/**
 * Presenta una {@link Operation} como herramienta MCP: publica su nombre, descripción y esquema
 * de entrada, y traduce cada llamada a un {@link OperationRequest} y el resultado a JSON. Una
 * excepción inesperada de la operación se responde como {@code INTERNAL_ERROR} (D-009).
 */
final class ToolAdapter {

    private static final Logger LOGGER = LoggerFactory.getLogger(ToolAdapter.class);

    private final Operation operation;
    private final Workspace workspace;
    private final McpJsonMapper jsonMapper;

    ToolAdapter(Operation operation, Workspace workspace, McpJsonMapper jsonMapper) {
        this.operation = operation;
        this.workspace = workspace;
        this.jsonMapper = jsonMapper;
    }

    SyncToolSpecification specification() {
        Tool tool = operation.describeOn((name, description, parameters) ->
                Tool.builder(name.toString(), parameters.jsonSchema()).description(description).build());
        return SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> call(request))
                .build();
    }

    private CallToolResult call(CallToolRequest request) {
        Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
        return outcomeOf(new OperationRequest(arguments)).renderOn(new CallToolResultWriter());
    }

    private Outcome outcomeOf(OperationRequest request) {
        try {
            return operation.execute(workspace, request);
        } catch (RuntimeException | StackOverflowError e) {
            OperationId name = operation.describeOn((operationName, description, parameters) -> operationName);
            UUID executionId = UUID.randomUUID();
            LOGGER.error("Falla interna al ejecutar {} (opId {})", name, executionId, e);
            return ServerFault.loggedOnly(name, executionId, e);
        }
    }

    /** Un rechazo viaja con {@code isError: true} para que el modelo lo vea y se corrija (DECISIONS D-009). */
    private final class CallToolResultWriter implements ResponseWriter<CallToolResult> {

        @Override
        public CallToolResult success(Map<String, Object> response) {
            return result(response, false);
        }

        @Override
        public CallToolResult failure(Map<String, Object> response) {
            return result(response, true);
        }

        private CallToolResult result(Map<String, Object> response, boolean isError) {
            return CallToolResult.builder()
                    .addTextContent(asJson(response))
                    .structuredContent(response)
                    .isError(isError)
                    .build();
        }

        private String asJson(Map<String, Object> response) {
            try {
                return jsonMapper.writeValueAsString(response);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
