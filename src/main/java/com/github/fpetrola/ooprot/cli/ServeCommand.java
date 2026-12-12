package com.github.fpetrola.ooprot.cli;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Supplier;

import javax.tools.JavaCompiler;

import com.github.fpetrola.ooprot.compile.InMemoryCompiler;
import com.github.fpetrola.ooprot.operation.OperationCatalog;
import com.github.fpetrola.ooprot.pipeline.WritePipeline;
import com.github.fpetrola.ooprot.protocol.McpServerBootstrap;
import com.github.fpetrola.ooprot.rules.Profile;
import com.github.fpetrola.ooprot.rules.RuleSet;
import com.github.fpetrola.ooprot.workspace.Workspace;
import com.github.fpetrola.ooprot.workspace.WorkspaceInUseException;

/**
 * {@code serve --workspace <ruta>}: atiende el protocolo MCP por stdio sobre el proyecto gobernado
 * hasta que el cliente cierra la entrada. Todo mensaje propio va a stderr: stdout es del protocolo.
 * Exige un JDK (javac en memoria); si solo hay un JRE, falla al arrancar.
 */
final class ServeCommand implements Command {

    private static final String NAME = "serve";
    private static final String WORKSPACE_OPTION = "--workspace";
    private static final int FAILURE = 1;

    private final InputStream in;
    private final OutputStream out;
    private final PrintStream err;
    private final Supplier<JavaCompiler> systemCompiler;

    ServeCommand(InputStream in, OutputStream out, PrintStream err, Supplier<JavaCompiler> systemCompiler) {
        this.in = in;
        this.out = out;
        this.err = err;
        this.systemCompiler = systemCompiler;
    }

    @Override
    public boolean answersTo(String name) {
        return NAME.equals(name);
    }

    @Override
    public int run(List<String> arguments) {
        Path workspace = workspaceIn(arguments);
        if (systemCompiler.get() == null) {
            err.println("oop-protocol: no se encontró javac. El servidor necesita un JDK (no un JRE) para"
                    + " compilar en memoria; ejecútelo con el java de un JDK 25.");
            return FAILURE;
        }
        Workspace governed;
        try {
            governed = Workspace.at(workspace);
        } catch (IllegalArgumentException e) {
            err.println("oop-protocol: configuración inválida en " + workspace + ": " + e.getMessage());
            return FAILURE;
        } catch (WorkspaceInUseException e) {
            err.println("oop-protocol: " + e.getMessage());
            return FAILURE;
        }
        try (governed) {
            err.println("oop-protocol: atendiendo MCP por stdio sobre el workspace " + workspace);
            RuleSet rules = Profile.DOMAIN.rulesWith(governed.ruleSettings());
            OperationCatalog catalog = OperationCatalog.production(rules, new WritePipeline(new InMemoryCompiler(), rules));
            new McpServerBootstrap(catalog, governed).serve(in, out);
            return 0;
        } catch (UncheckedIOException e) {
            err.println("oop-protocol: la sesión terminó por un error de entrada: " + e.getMessage());
            return FAILURE;
        }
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
