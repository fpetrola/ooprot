package com.github.fpetrola.ooprot.cli;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/** Punto de entrada: {@code java -jar oopprotocol.jar <comando> [argumentos]}. Despacha al subcomando. */
public final class Main {

    private static final int USAGE_ERROR = 2;

    private final List<Command> commands;
    private final PrintStream err;

    public Main(InputStream in, OutputStream out, PrintStream err) {
        this(in, out, err, ToolProvider::getSystemJavaCompiler);
    }

    /** Permite simular un entorno sin JDK: {@code systemCompiler} devuelve nulo si solo hay un JRE. */
    Main(InputStream in, OutputStream out, PrintStream err, Supplier<JavaCompiler> systemCompiler) {
        this.commands = List.of(new ServeCommand(in, out, err, systemCompiler), new AcceptTreeCommand(
                new PrintStream(out, true, java.nio.charset.StandardCharsets.UTF_8), err));
        this.err = err;
    }

    public static void main(String[] args) {
        System.exit(new Main(System.in, System.out, System.err).run(args));
    }

    public int run(String... args) {
        List<String> arguments = Arrays.asList(args);
        Optional<Command> command = arguments.isEmpty() ? Optional.empty() : commandNamed(arguments.getFirst());
        try {
            return command.map(found -> found.run(arguments.subList(1, arguments.size())))
                    .orElseGet(this::usage);
        } catch (InvalidUsageException e) {
            err.println("oop-protocol: " + e.getMessage());
            return usage();
        }
    }

    private Optional<Command> commandNamed(String name) {
        return commands.stream().filter(command -> command.answersTo(name)).findFirst();
    }

    private int usage() {
        err.println("Uso: java -jar oopprotocol.jar <comando>");
        err.println("Comandos:");
        commands.forEach(command -> {
            err.print("  ");
            command.describeUsageOn(err);
        });
        return USAGE_ERROR;
    }
}
