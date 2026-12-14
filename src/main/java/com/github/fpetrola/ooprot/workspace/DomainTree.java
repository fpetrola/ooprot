package com.github.fpetrola.ooprot.workspace;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;

import com.github.fpetrola.ooprot.config.ProtectedConfig;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;

import tools.jackson.databind.json.JsonMapper;

/**
 * La huella del dominio (D-167, tramo 12b): ruta y hash de cada {@code .java} del paquete de dominio, tal como lo dejó la
 * última escritura del protocolo o la última reconciliación del humano ({@code oopprotocol accept-tree}). Vive en
 * {@code .oop-protocol/tree.json}, al lado de la bitácora: así la CLI puede reconciliar mientras un {@code serve} tiene
 * tomado el workspace. Comparada con el árbol actual dice qué falta, qué sobra y qué cambió fuera del canal.
 *
 * <p>El hash es sobre la forma canónica impresa (el AST que imprime JavaParser), no sobre bytes: el formateo de un IDE o
 * el fin de línea no son cambios. Un archivo que no parsea se compara por su texto con los fines de línea normalizados.
 *
 * <p>Si no hay huella (un proyecto anterior a la versión 2, o un workspace recién creado), la primera comparación adopta
 * el árbol actual: no hay contra qué comparar y no se inventa una diferencia (cero falsos positivos).
 */
public final class DomainTree {

    public static final String FILE = "tree.json";

    private final Path root;
    private final Path domainDirectory;
    private final Path store;
    private final JavaParser parser;
    private final JsonMapper json = JsonMapper.builder().build();

    private DomainTree(Path root, Path domainDirectory, Path store, int javaRelease) {
        this.root = root;
        this.domainDirectory = domainDirectory;
        this.store = store;
        this.parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + javaRelease)));
    }

    /** La huella del proyecto con esa raíz, con su configuración protegida (no toma el candado del workspace). */
    public static DomainTree of(Path root) {
        Path normalized = root.toAbsolutePath().normalize();
        return of(normalized, ProtectedConfig.readFrom(normalized));
    }

    static DomainTree of(Path root, ProtectedConfig config) {
        return new DomainTree(root, config.domainDirectory(), root.resolve(".oop-protocol").resolve(FILE),
                config.javaRelease());
    }

    /**
     * Las diferencias entre la huella guardada y el árbol actual; vacío si coinciden. Sin huella guardada, adopta el
     * árbol actual y no informa nada.
     */
    public synchronized Optional<TreeDifference> differences() {
        Map<String, String> current = current();
        Optional<Map<String, String>> stored = stored();
        if (stored.isEmpty()) {
            save(current);
            return Optional.empty();
        }
        TreeDifference difference = TreeDifference.between(stored.get(), current);
        return difference.isEmpty() ? Optional.empty() : Optional.of(difference);
    }

    /**
     * Reconciliación del humano ({@code accept-tree}): la huella pasa a ser el árbol actual. Devuelve lo que se aceptó
     * (vacío si no había diferencias).
     */
    public synchronized TreeDifference accept() {
        Map<String, String> current = current();
        TreeDifference accepted = TreeDifference.between(stored().orElse(current), current);
        save(current);
        return accepted;
    }

    /**
     * Después de una escritura aplicada: la huella toma los archivos que escribió o borró el protocolo, y nada más. Lo
     * que cambió fuera del canal en otros archivos sigue siendo diferencia. Sin huella guardada, adopta el árbol entero.
     */
    synchronized void record(ChangeSet changes) {
        Optional<Map<String, String>> stored = stored();
        if (stored.isEmpty()) {
            save(current());
            return;
        }
        Map<String, String> updated = new TreeMap<>(stored.get());
        changes.forEachChange(change -> {
            String file = change.describe();
            if (change instanceof FileChange.Write write) {
                if (write.file().toString().endsWith(".java")) {
                    updated.put(file, hash(write.content()));
                }
            } else {
                updated.remove(file);
            }
        });
        save(updated);
    }

    private Map<String, String> current() {
        Path domain = root.resolve(domainDirectory);
        Map<String, String> files = new TreeMap<>();
        if (!Files.isDirectory(domain, LinkOption.NOFOLLOW_LINKS)) {
            return files;
        }
        try (Stream<Path> walked = Files.walk(domain)) {
            for (Path file : walked.filter(DomainTree::isJavaSource).toList()) {
                try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
                    files.put(root.relativize(file).toString().replace('\\', '/'),
                            hash(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el dominio en " + domain + " para su huella", e);
        }
        return files;
    }

    @SuppressWarnings("unchecked")
    private Optional<Map<String, String>> stored() {
        if (!Files.isRegularFile(store, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }
        try {
            Map<String, Object> read = json.readValue(Files.readString(store), Map.class);
            Map<String, String> files = new TreeMap<>();
            if (read.get("files") instanceof Map<?, ?> found) {
                found.forEach((file, hash) -> files.put(String.valueOf(file), String.valueOf(hash)));
            }
            return Optional.of(files);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la huella del dominio " + store, e);
        } catch (RuntimeException e) {
            // Una huella ilegible no es una huella: falla cerrado con una diferencia de todo el árbol.
            return Optional.of(Map.of());
        }
    }

    private void save(Map<String, String> files) {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("version", 1);
        content.put("files", files);
        try {
            Files.createDirectories(store.getParent());
            Path temporary = store.resolveSibling("." + FILE + "." + UUID.randomUUID() + ".tmp");
            Files.writeString(temporary, json.writerWithDefaultPrettyPrinter().writeValueAsString(content));
            Files.move(temporary, store, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la huella del dominio " + store, e);
        }
    }

    /** El hash de la forma canónica impresa; si no parsea, del texto con fines de línea normalizados. */
    String hash(String source) {
        ParseResult<CompilationUnit> parsed = parser.parse(source);
        String canonical = parsed.isSuccessful() && parsed.getResult().isPresent()
                ? parsed.getResult().get().toString()
                : source.replace("\r\n", "\n").strip();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("La JVM no tiene SHA-256", e);
        }
    }

    private static boolean isJavaSource(Path file) {
        return Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) && file.getFileName().toString().endsWith(".java");
    }

    /** Lo que falta, sobra o cambió en el árbol respecto de la huella, por ruta relativa al proyecto y en orden. */
    public record TreeDifference(List<String> missing, List<String> extra, List<String> changed) {

        public TreeDifference {
            missing = List.copyOf(missing);
            extra = List.copyOf(extra);
            changed = List.copyOf(changed);
        }

        static TreeDifference between(Map<String, String> stored, Map<String, String> current) {
            List<String> missing = new ArrayList<>();
            List<String> changed = new ArrayList<>();
            stored.forEach((file, hash) -> {
                if (!current.containsKey(file)) {
                    missing.add(file);
                } else if (!current.get(file).equals(hash)) {
                    changed.add(file);
                }
            });
            List<String> extra = current.keySet().stream().filter(file -> !stored.containsKey(file)).toList();
            return new TreeDifference(missing, extra, changed);
        }

        public boolean isEmpty() {
            return missing.isEmpty() && extra.isEmpty() && changed.isEmpty();
        }

        /** {@code {missing, extra, changed}}, para la evidencia y la bitácora. */
        public Map<String, Object> asJsonObject() {
            Map<String, Object> object = new LinkedHashMap<>();
            object.put("missing", missing);
            object.put("extra", extra);
            object.put("changed", changed);
            return object;
        }
    }
}
