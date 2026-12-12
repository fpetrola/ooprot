package com.github.fpetrola.ooprot.cli;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.protocol.McpServerBootstrap;

/**
 * {@code serve --workspace <ruta>}: atiende el protocolo MCP por stdio sobre el proyecto gobernado
 * hasta que el cliente cierra la entrada. Todo mensaje propio va a stderr: stdout es del protocolo.
 */
final class ServeCommand implements Command {

    private static final String NAME = "serve";
    private static final String WORKSPACE_OPTION = "--workspace";

    private final InputStream in;
    private final OutputStream out;
    private final PrintStream err;

    ServeCommand(InputStream in, OutputStream out, PrintStream err) {
        this.in = in;
        this.out = out;
        this.err = err;
    }

    @Override
    public boolean answersTo(String name) {
        return NAME.equals(name);
    }

    @Override
    public int run(List<String> arguments) {
        Path workspace = workspaceIn(arguments);
        err.println("oop-protocol: atendiendo MCP por stdio sobre el workspace " + workspace);
        new McpServerBootstrap(OperationCatalog.standard()).serve(in, out);
        return 0;
    }

    @Override
    public void describeUsageOn(PrintStream err) {
        err.println(NAME + " " + WORKSPACE_OPTION + " <ruta>   atiende el protocolo MCP por stdio sobre el proyecto gobernado");
    }

    private static Path workspaceIn(List<String> arguments) {
        if (arguments.size() != 2 || !WORKSPACE_OPTION.equals(arguments.getFirst())) {
            throw new InvalidUsageException(NAME + " espera exactamente " + WORKSPACE_OPTION + " <ruta>");
        }
        Path workspace = Path.of(arguments.get(1)).toAbsolutePath().normalize();
        if (!Files.isDirectory(workspace)) {
            throw new InvalidUsageException("el workspace no es un directorio existente: " + workspace);
        }
        return workspace;
    }
}
