package com.github.fpetrola.ooprot.compile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;

import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.fpetrola.ooprot.workspace.SnapshotCompiler;

/**
 * Compila una foto del dominio completa con {@code javax.tools}, sin tocar disco: los fuentes salen
 * de la foto y las clases generadas se descartan en memoria. El dominio solo ve el JDK de su
 * {@code --release}: el classpath del servidor no le es visible.
 */
public final class InMemoryCompiler implements SnapshotCompiler<CompilationDiagnostics> {

    private final JavaCompiler javac;

    public InMemoryCompiler() {
        this.javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) {
            throw new IllegalStateException("No hay javac: el servidor necesita un JDK, no un JRE");
        }
    }

    public CompilationDiagnostics compile(DomainSnapshot snapshot) {
        return snapshot.compileWith(this);
    }

    @Override
    public CompilationDiagnostics compile(int javaRelease, Map<String, String> sourcesByQualifiedName) {
        if (sourcesByQualifiedName.isEmpty()) {
            return CompilationDiagnostics.clean();
        }
        List<SourceFile> sources = new ArrayList<>();
        sourcesByQualifiedName.forEach((name, text) -> sources.add(new SourceFile(name, text)));
        DiagnosticCollector<JavaFileObject> collector = new DiagnosticCollector<>();
        try (StandardJavaFileManager standard = javac.getStandardFileManager(collector, Locale.ROOT, StandardCharsets.UTF_8)) {
            standard.setLocation(StandardLocation.CLASS_PATH, List.of());
            standard.setLocation(StandardLocation.SOURCE_PATH, List.of());
            javac.getTask(new StringWriter(), new DiscardingFileManager(standard), collector,
                    List.of("--release", Integer.toString(javaRelease), "-proc:none", "-Xlint:none", "-g:none"),
                    null, sources).call();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new CompilationDiagnostics(errorsIn(collector));
    }

    private static List<Map<String, Object>> errorsIn(DiagnosticCollector<JavaFileObject> collector) {
        List<Map<String, Object>> errors = new ArrayList<>();
        for (Diagnostic<? extends JavaFileObject> diagnostic : collector.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("class", diagnostic.getSource() instanceof SourceFile source ? source.qualifiedName : "");
                error.put("line", diagnostic.getLineNumber());
                error.put("message", diagnostic.getMessage(Locale.ROOT));
                errors.add(error);
            }
        }
        return errors;
    }

    /** Un fuente de la foto, en memoria. */
    private static final class SourceFile extends SimpleJavaFileObject {

        private final String qualifiedName;
        private final String text;

        SourceFile(String qualifiedName, String text) {
            super(URI.create("string:///" + qualifiedName.replace('.', '/') + Kind.SOURCE.extension), Kind.SOURCE);
            this.qualifiedName = qualifiedName;
            this.text = text;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return text;
        }
    }

    /** Las clases generadas van a memoria y se descartan: compilar no crea archivos. */
    private static final class DiscardingFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {

        DiscardingFileManager(StandardJavaFileManager standard) {
            super(standard);
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className, JavaFileObject.Kind kind,
                FileObject sibling) {
            return new SimpleJavaFileObject(URI.create("mem:///" + className.replace('.', '/') + kind.extension), kind) {
                @Override
                public OutputStream openOutputStream() {
                    return new ByteArrayOutputStream();
                }
            };
        }
    }
}
