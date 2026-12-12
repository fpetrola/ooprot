package com.github.fpetrola.ooprot.workspace;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fpetrola.ooprot.config.ProtectedConfig;
import com.github.fpetrola.ooprot.parser.SnippetParser;

/**
 * El proyecto gobernado: su raíz, su configuración protegida y el paquete de dominio, que es la
 * única área que escribe el servidor. Entrega fotos del dominio y escribe conjuntos de cambios
 * validados. Las operaciones lo reciben como colaborador; nunca reciben una ruta para buscarlo.
 */
public final class Workspace {

    private static final Logger LOGGER = LoggerFactory.getLogger(Workspace.class);
    private static final Path PROTOCOL_DIRECTORY = Path.of(".oop-protocol");
    private static final Pattern TEMPORARY = Pattern.compile("\\..+\\.[0-9a-f-]{36}\\.oop-tmp");
    private static final Pattern BACKUP = Pattern.compile("\\..+\\.[0-9a-f-]{36}\\.oop-bak");

    private final Path root;
    private final ProtectedConfig config;

    private Workspace(Path root, ProtectedConfig config) {
        this.root = root;
        this.config = config;
    }

    /**
     * El workspace con raíz dada, con su {@code .oop-protocol/config.json} o el perfil por defecto. Al
     * abrirse barre los restos de una escritura interrumpida (D-033): borra los temporales
     * ({@code .oop-tmp}) y mueve los respaldos ({@code .oop-bak}) a {@code .oop-protocol/recovered/},
     * porque un respaldo huérfano puede ser la única copia de un archivo. Antes verifica que el
     * paquete de dominio no se alcance por un enlace simbólico: si es así, falla con
     * {@link IllegalArgumentException} sin barrer nada (D-032).
     */
    public static Workspace at(Path root) {
        Path normalized = root.toAbsolutePath().normalize();
        ProtectedConfig config = ProtectedConfig.readFrom(normalized);
        if (!new NoLinksPath(normalized, config.domainDirectory()).holds()) {
            throw new IllegalArgumentException("El paquete de dominio " + config.domainDirectory()
                    + " se alcanza a través de un enlace simbólico; el servidor no lo sigue");
        }
        Workspace workspace = new Workspace(normalized, config);
        workspace.sweepInterruptedWrites();
        return workspace;
    }

    /**
     * Una foto del dominio tal como está hoy en disco. No sigue enlaces simbólicos: un archivo que es
     * un enlace no se lee, y un paquete de dominio alcanzado por un enlace es un error (D-032).
     */
    public DomainSnapshot snapshot() {
        Path domain = root.resolve(config.domainDirectory());
        Map<Path, String> sources = new TreeMap<>();
        if (Files.exists(domain, LinkOption.NOFOLLOW_LINKS)) {
            if (!new NoLinksPath(root, config.domainDirectory()).holds()) {
                throw new IllegalStateException("El paquete de dominio " + domain
                        + " se alcanza a través de un enlace simbólico; el servidor no lo sigue");
            }
            try (Stream<Path> files = Files.walk(domain)) {
                for (Path file : files.filter(Workspace::isJavaSource).toList()) {
                    sources.put(root.relativize(file), readWithoutFollowingLinks(file));
                }
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo leer el dominio en " + domain, e);
            }
        }
        return DomainSnapshot.of(config, sources);
    }

    /** El parser de fragmentos con el nivel de lenguaje del dominio. */
    public SnippetParser snippetParser() {
        return new SnippetParser(config.javaRelease());
    }

    /**
     * Escribe los cambios en forma atómica y, como parte del mismo commit, ejecuta {@code finalStep}
     * (la entrada de bitácora): si falla, se deshace todo. Rechaza cambios fuera del paquete de dominio.
     */
    public void commit(ChangeSet changes, Runnable finalStep) {
        if (!changes.staysWithin(config.domainDirectory())) {
            throw new IllegalArgumentException("Cambios fuera del paquete de dominio (" + config.domainDirectory()
                    + "): " + changes.files());
        }
        changes.forEachChange(change -> {
            if (!new NoLinksPath(root, change.file()).holds()) {
                throw new IllegalArgumentException("El archivo " + change.describe()
                        + " se alcanza a través de un enlace simbólico; el servidor no escribe a través de enlaces");
            }
        });
        new AtomicWriter(root).write(changes, finalStep);
    }

    /** Un archivo del directorio {@code .oop-protocol/} del proyecto (bitácora, escalaciones...). */
    public Path protocolFile(String name) {
        return root.resolve(PROTOCOL_DIRECTORY).resolve(name);
    }

    @Override
    public String toString() {
        return root.toString();
    }

    private void sweepInterruptedWrites() {
        Path domain = root.resolve(config.domainDirectory());
        if (!Files.isDirectory(domain, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        try (Stream<Path> files = Files.walk(domain)) {
            for (Path file : files.filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)).toList()) {
                String name = file.getFileName().toString();
                if (TEMPORARY.matcher(name).matches()) {
                    LOGGER.warn("Se borra un temporal de una escritura interrumpida: {}", file);
                    Files.delete(file);
                } else if (BACKUP.matcher(name).matches()) {
                    Path recovered = protocolFile("recovered").resolve(name);
                    LOGGER.warn("Respaldo de una escritura interrumpida movido a {}; revisarlo a mano", recovered);
                    Files.createDirectories(recovered.getParent());
                    Files.move(file, recovered);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron barrer los restos de escrituras interrumpidas en " + domain, e);
        }
    }

    private static boolean isJavaSource(Path file) {
        return Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && file.getFileName().toString().endsWith(".java");
    }

    private static String readWithoutFollowingLinks(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
