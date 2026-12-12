package com.github.fpetrola.ooprot.protocol;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.workspace.Workspace;

import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;

/**
 * Arma el servidor MCP (API legacy del SDK 2.2.1, transporte stdio) con una herramienta por
 * cada operación del catálogo, y lo atiende hasta que se cierra la entrada.
 */
public final class McpServerBootstrap {

    private static final String SERVER_NAME = "oop-protocol";
    private static final String SERVER_VERSION = "0.1.0-fase1";
    private static final String INSTRUCTIONS = """
            Este servidor es el único canal de escritura sobre el paquete de dominio del proyecto.
            No ofrece escritura libre: solo operaciones OOP. Un rechazo explica la regla, la evidencia,
            el motivo, qué hacer (required) y qué atajos no sirven (not_valid).""";

    private final OperationCatalog catalog;
    private final Workspace workspace;
    private final McpJsonMapper jsonMapper;

    public McpServerBootstrap(OperationCatalog catalog, Workspace workspace) {
        this.catalog = catalog;
        this.workspace = workspace;
        this.jsonMapper = McpJsonDefaults.getMapper();
    }

    /**
     * Atiende el protocolo sobre los streams dados y vuelve cuando la entrada termina. Si la entrada
     * termina por un error de lectura, cierra el servidor y propaga una {@link java.io.UncheckedIOException}.
     */
    public void serve(InputStream input, OutputStream output) {
        JsonRpcInputFilter inputFilter = new JsonRpcInputFilter(input, jsonMapper);
        McpSyncServer server = McpServer.sync(new StdioServerTransportProvider(jsonMapper, inputFilter.filtered(), output))
                .serverInfo(SERVER_NAME, SERVER_VERSION)
                .capabilities(ServerCapabilities.builder().tools(false).build())
                .instructions(INSTRUCTIONS)
                .validateToolInputs(false)
                .tools(toolSpecifications())
                .build();
        try {
            inputFilter.forwardUntilEnd();
        } finally {
            server.closeGracefully();
        }
    }

    private List<SyncToolSpecification> toolSpecifications() {
        List<SyncToolSpecification> specifications = new ArrayList<>();
        catalog.forEach(operation -> specifications.add(new ToolAdapter(operation, workspace, jsonMapper).specification()));
        return specifications;
    }
}
