package com.github.fpetrola.ooprot.cli;

import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.github.fpetrola.ooprot.audit.OperationJournal;
import com.github.fpetrola.ooprot.workspace.DomainTree;

/**
 * {@code accept-tree --workspace <ruta>} (D-167, tramo 12b): el humano reconcilia el paquete de dominio con la huella
 * que dejó el protocolo. Lo que falta, sobra o cambió fuera del canal pasa a ser el árbol aceptado, y queda una línea
 * {@code acceptTree} en la bitácora con la lista. Está fuera del MCP a propósito: la LLM no puede reconciliar lo que
 * hizo por fuera. No toma el candado del workspace: se puede correr con un {@code serve} atendiendo.
 */
final class AcceptTreeCommand implements Command {

    private static final String NAME = "accept-tree";
    private static final String WORKSPACE_OPTION = "--workspace";
    private static final int FAILURE = 1;

    private final PrintStream out;
    private final PrintStream err;

    AcceptTreeCommand(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    @Override
    public boolean answersTo(String name) {
        return NAME.equals(name);
    }

    @Override
    public int run(List<String> arguments) {
        if (arguments.size() != 2 || !WORKSPACE_OPTION.equals(arguments.getFirst())) {
            throw new InvalidUsageException(NAME + " espera exactamente " + WORKSPACE_OPTION + " <ruta>");
        }
        Path workspace = Path.of(arguments.get(1)).toAbsolutePath().normalize();
        if (!Files.isDirectory(workspace)) {
            throw new InvalidUsageException("el workspace no es un directorio existente: " + workspace);
        }
        DomainTree.TreeDifference accepted;
        try {
            accepted = DomainTree.of(workspace).accept();
        } catch (IllegalArgumentException e) {
            err.println("oop-protocol: configuración inválida en " + workspace + ": " + e.getMessage());
            return FAILURE;
        }
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("opId", UUID.randomUUID().toString());
        line.put("at", Instant.now().toString());
        line.put("op", "acceptTree");
        line.put("args", Map.of());
        line.put("status", "ok");
        line.put("rule", null);
        line.put("files", List.of());
        line.put("accepted", accepted.asJsonObject());
        new OperationJournal(workspace.resolve(".oop-protocol").resolve("audit.jsonl")).appendLine(line);
        out.println("oop-protocol: árbol aceptado en " + workspace + ": " + accepted.missing().size() + " faltan, "
                + accepted.extra().size() + " sobran, " + accepted.changed().size() + " cambiaron.");
        accepted.missing().forEach(file -> out.println("  falta   " + file));
        accepted.extra().forEach(file -> out.println("  sobra   " + file));
        accepted.changed().forEach(file -> out.println("  cambió  " + file));
        return 0;
    }

    @Override
    public void describeUsageOn(PrintStream err) {
        err.println(NAME + " " + WORKSPACE_OPTION + " <ruta>   acepta como propio el dominio cambiado fuera del protocolo"
                + " (OUT_OF_CHANNEL)");
    }
}
