package com.github.fpetrola.ooprot.workspace;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.github.fpetrola.ooprot.audit.OperationJournal;
import com.github.fpetrola.ooprot.config.ProtectedConfig;
import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.parser.SnippetParser;

/**
 * El proyecto gobernado: su raíz, su configuración protegida y el paquete de dominio, que es la
 * única área que escribe el servidor. Entrega fotos del dominio y escribe conjuntos de cambios
 * validados. Las operaciones lo reciben como colaborador; nunca reciben una ruta para buscarlo. Lleva la
 * bitácora del proyecto y, con ella, la sesión de trabajo.
 *
 * <p>Una foto nunca lee el disco a mitad de un commit: las fotos toman la parte de lectura de un
 * {@link ReadWriteLock} y el commit la de escritura. Mientras está abierto, el workspace tiene
 * tomado un candado del sistema operativo sobre {@code .oop-protocol/serve.lock}, así un segundo
 * {@code serve} sobre el mismo proyecto no arranca (D-037). Cerrarlo libera el candado.
 */
public final class Workspace implements AutoCloseable {

    private static final Logger LOGGER = LoggerFactory.getLogger(Workspace.class);
    private static final Path PROTOCOL_DIRECTORY = Path.of(".oop-protocol");
    private static final Pattern TEMPORARY = Pattern.compile("\\..+\\.[0-9a-f-]{36}\\.oop-tmp");
    private static final Pattern BACKUP = Pattern.compile("\\..+\\.[0-9a-f-]{36}\\.oop-bak");

    private static final String LOCK_FILE = "serve.lock";
    private static final String JOURNAL_FILE = "audit.jsonl";

    private final Path root;
    private final ProtectedConfig config;
    private final FileLock processLock;
    private final ReadWriteLock diskLock = new ReentrantReadWriteLock(true);
    private final OperationJournal journal;
    private final DomainTree tree;

    /** Con el candado ya tomado: lee la bitácora (y reconstruye la sesión) sin que otro proceso la esté escribiendo. */
    private Workspace(Path root, ProtectedConfig config, FileLock processLock) {
        this.root = root;
        this.config = config;
        this.processLock = processLock;
        this.journal = new OperationJournal(root.resolve(PROTOCOL_DIRECTORY).resolve(JOURNAL_FILE));
        this.tree = DomainTree.of(root, config);
    }

    /**
     * El workspace con raíz dada, con su {@code .oop-protocol/config.json} o el perfil por defecto. Al
     * abrirse barre los restos de una escritura interrumpida (D-033): borra los temporales
     * ({@code .oop-tmp}) y mueve los respaldos ({@code .oop-bak}) a {@code .oop-protocol/recovered/},
     * porque un respaldo huérfano puede ser la única copia de un archivo. Antes verifica que el
     * paquete de dominio no se alcance por un enlace simbólico: si es así, falla con
     * {@link IllegalArgumentException} sin barrer nada (D-032); lo mismo si {@code .oop-protocol/} es un
     * enlace (ahí van la bitácora y el candado). Y antes de barrer toma el candado del
     * workspace: si otro {@code serve} lo tiene, falla con {@link WorkspaceInUseException} sin barrer
     * nada, porque los restos podrían ser de un commit en curso del otro (D-037).
     */
    public static Workspace at(Path root) {
        Path normalized = root.toAbsolutePath().normalize();
        ProtectedConfig config = ProtectedConfig.readFrom(normalized);
        if (!new NoLinksPath(normalized, config.domainDirectory()).holds()) {
            throw new IllegalArgumentException("El paquete de dominio " + config.domainDirectory()
                    + " se alcanza a través de un enlace simbólico; el servidor no lo sigue");
        }
        if (!new NoLinksPath(normalized, PROTOCOL_DIRECTORY).holds()) {
            throw new IllegalArgumentException("El directorio " + PROTOCOL_DIRECTORY
                    + " es un enlace simbólico; el servidor no escribe la bitácora ni el candado a través de él");
        }
        FileLock lock = lockFor(normalized);
        Workspace workspace;
        try {
            workspace = new Workspace(normalized, config, lock);
        } catch (RuntimeException e) {
            closeQuietly(lock.channel());
            throw e;
        }
        try {
            workspace.sweepInterruptedWrites();
        } catch (RuntimeException e) {
            workspace.close();
            throw e;
        }
        return workspace;
    }

    /**
     * Una foto del dominio tal como está hoy en disco. No sigue enlaces simbólicos: un archivo que es
     * un enlace no se lee, y un paquete de dominio alcanzado por un enlace es un error (D-032).
     */
    public DomainSnapshot snapshot() {
        Map<Path, String> sources;
        Map<Path, String> outside;
        diskLock.readLock().lock();
        try {
            sources = readDomain();
            outside = readOutsideDomain();
        } finally {
            diskLock.readLock().unlock();
        }
        return DomainSnapshot.of(config, sources, outside);
    }

    /**
     * Los fuentes Java del proyecto fuera del paquete de dominio ({@code src/**}: la aplicación, los tests):
     * el servidor no los escribe, pero tiene que saber si construyen una clase del dominio (D-070).
     */
    private Map<Path, String> readOutsideDomain() {
        Path sourcesRoot = root.resolve("src");
        Path domain = root.resolve(config.domainDirectory());
        Map<Path, String> outside = new TreeMap<>();
        if (!Files.isDirectory(sourcesRoot, LinkOption.NOFOLLOW_LINKS)) {
            return outside;
        }
        try (Stream<Path> files = Files.walk(sourcesRoot)) {
            for (Path file : files.filter(Workspace::isJavaSource).filter(file -> !file.startsWith(domain)).toList()) {
                outside.put(root.relativize(file), readWithoutFollowingLinks(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron leer los fuentes de " + sourcesRoot, e);
        }
        return outside;
    }

    private Map<Path, String> readDomain() {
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
        return sources;
    }

    /** Los léxicos, umbrales y listas blancas de las reglas, de la config protegida del proyecto. */
    public RuleSettings ruleSettings() {
        return config.ruleSettings();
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
        diskLock.writeLock().lock();
        try {
            new AtomicWriter(root).write(changes, () -> {
                finalStep.run();
                tree.record(changes);
            });
        } finally {
            diskLock.writeLock().unlock();
        }
    }

    /**
     * Lo que cambió en el paquete de dominio fuera del protocolo desde la última escritura aplicada o la última
     * reconciliación ({@code accept-tree}): archivos que faltan, sobran o cambiaron ({@code OUT_OF_CHANNEL}, D-167).
     * Vacío si el árbol coincide con la huella, o si todavía no había huella (se adopta el árbol actual).
     */
    public Optional<DomainTree.TreeDifference> outOfChannel() {
        diskLock.readLock().lock();
        try {
            return tree.differences();
        } finally {
            diskLock.readLock().unlock();
        }
    }

    /**
     * La bitácora del proyecto ({@code .oop-protocol/audit.jsonl}), una sola por workspace abierto, con la sesión
     * de trabajo que se reconstruyó de ella al abrirlo (Fase 5).
     */
    public OperationJournal journal() {
        return journal;
    }

    /** Un archivo del directorio {@code .oop-protocol/} del proyecto (bitácora, escalaciones...). */
    public Path protocolFile(String name) {
        return root.resolve(PROTOCOL_DIRECTORY).resolve(name);
    }

    /** Libera el candado del workspace: otro {@code serve} ya puede abrirlo. Cerrarlo otra vez no hace nada. */
    @Override
    public void close() {
        if (!processLock.channel().isOpen()) {
            return;
        }
        try {
            processLock.release();
            processLock.channel().close();
        } catch (IOException e) {
            LOGGER.warn("No se pudo liberar el candado del workspace {}", root, e);
        }
    }

    @Override
    public String toString() {
        return root.toString();
    }

    /**
     * Toma el candado exclusivo de {@code .oop-protocol/serve.lock}. {@code tryLock} lo pide al sistema
     * operativo (otro proceso) y lanza {@link OverlappingFileLockException} si ya lo tiene este proceso.
     */
    private static FileLock lockFor(Path root) {
        Path lockFile = root.resolve(PROTOCOL_DIRECTORY).resolve(LOCK_FILE);
        FileChannel channel = null;
        try {
            Files.createDirectories(lockFile.getParent());
            channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                    LinkOption.NOFOLLOW_LINKS);
            FileLock lock = channel.tryLock();
            if (lock == null) {
                throw inUse(root);
            }
            return lock;
        } catch (OverlappingFileLockException e) {
            closeQuietly(channel);
            throw inUse(root);
        } catch (WorkspaceInUseException e) {
            closeQuietly(channel);
            throw e;
        } catch (IOException e) {
            closeQuietly(channel);
            throw new UncheckedIOException("No se pudo tomar el candado del workspace en " + lockFile, e);
        }
    }

    private static WorkspaceInUseException inUse(Path root) {
        return new WorkspaceInUseException("El workspace " + root + " está abierto por otro proceso serve (candado "
                + PROTOCOL_DIRECTORY.resolve(LOCK_FILE) + " tomado); no se pueden atender dos a la vez");
    }

    private static void closeQuietly(FileChannel channel) {
        if (channel == null) {
            return;
        }
        try {
            channel.close();
        } catch (IOException e) {
            LOGGER.warn("No se pudo cerrar el canal del candado", e);
        }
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
