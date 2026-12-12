package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.github.fpetrola.ooprot.config.ProtectedConfig;
import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.ClassSource;
import com.github.fpetrola.ooprot.model.ConceptView;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.parser.SnapshotTypeSolver;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.printer.DefaultPrettyPrinter;

/**
 * Foto inmutable del dominio: los fuentes del paquete de dominio parseados, con tipos resueltos
 * contra la propia foto y el JDK. Responde preguntas sobre el código y propone cambios; aplicarle
 * un {@link ChangeSet} produce <em>otra</em> foto, la original no cambia. Los escapes Unicode se
 * traducen antes de parsear, como hace javac, para que el AST sea el código que se compila (D-030).
 */
public final class DomainSnapshot {

    private final ProtectedConfig config;
    private final Map<Path, String> sources;
    private final Map<Path, DomainType> types;
    private final Map<ClassName, DomainType> typesByName;

    private DomainSnapshot(ProtectedConfig config, Map<Path, String> sources) {
        this.config = config;
        this.sources = Collections.unmodifiableMap(new TreeMap<>(sources));
        this.types = parse(config, this.sources);
        Map<ClassName, DomainType> byName = new LinkedHashMap<>();
        types.values().forEach(type -> type.addTo(byName));
        this.typesByName = Collections.unmodifiableMap(byName);
    }

    /** Arma la foto con los fuentes dados (rutas relativas a la raíz del workspace). */
    static DomainSnapshot of(ProtectedConfig config, Map<Path, String> sources) {
        return new DomainSnapshot(config, sources);
    }

    public boolean contains(ClassName name) {
        return typesByName.containsKey(name);
    }

    /** Cada tipo del dominio como vista de lectura, en el orden de sus archivos. */
    public List<ConceptView> concepts() {
        return types.values().stream().map(DomainType::view).flatMap(Optional::stream).toList();
    }

    /** El nombre calificado de una clase del dominio, o vacío si no está en la foto. */
    public Optional<String> qualifiedNameOf(ClassName name) {
        return Optional.ofNullable(typesByName.get(name)).flatMap(DomainType::qualifiedName);
    }

    /** El texto de una clase del dominio tal como está en la foto, o vacío si no está. */
    public Optional<ClassSource> sourceOf(ClassName name) {
        return Optional.ofNullable(typesByName.get(name)).flatMap(type -> type.sourceFrom(sources));
    }

    /** Si el paquete es el de dominio o uno de sus subpaquetes. */
    public boolean governs(PackageName packageName) {
        return packageName.isWithin(new PackageName(config.domainPackage()));
    }

    /** Lo que responde el inspector sobre la declaración de una clase, o vacío si no está en la foto. */
    public <T> Optional<T> inspect(ClassName name, TypeInspector<T> inspector) {
        return Optional.ofNullable(typesByName.get(name)).flatMap(type -> type.inspectedBy(inspector));
    }

    /**
     * Lo que responde el inspector sobre cada clase de esta foto que toca el conjunto de cambios, por
     * nombre calificado. Un archivo nuevo no está en la foto de antes; uno borrado, en la de después.
     */
    public <T> Map<String, T> inspectEach(ChangeSet changes, TypeInspector<T> inspector) {
        Map<String, T> inspected = new LinkedHashMap<>();
        changes.forEachChange(change -> Optional.ofNullable(types.get(change.file())).ifPresent(type ->
                type.qualifiedName().ifPresent(qualified ->
                        type.inspectedBy(inspector).ifPresent(answer -> inspected.put(qualified, answer)))));
        return Collections.unmodifiableMap(inspected);
    }

    /** Las clases del dominio que envían {@code selector} a instancias de {@code receiver}. Falla cerrado. */
    public Set<ClassName> sendersOf(ClassName receiver, Selector selector) {
        String qualifiedReceiver = receiver.qualifiedIn(config.domainPackage());
        return classesWhere(type -> type.sends(qualifiedReceiver, selector));
    }

    /** Las clases del dominio que construyen instancias de la clase dada. Falla cerrado. */
    public Set<ClassName> constructionSitesOf(ClassName constructed) {
        String qualifiedName = constructed.qualifiedIn(config.domainPackage());
        return classesWhere(type -> type.constructs(constructed, qualifiedName));
    }

    /** Propone una clase nueva y pública en el paquete de dominio, con la forma que le dé {@code shape}. */
    public ChangeSet newClass(ClassName name, Consumer<ClassOrInterfaceDeclaration> shape) {
        CompilationUnit unit = new CompilationUnit(config.domainPackage());
        shape.accept(unit.addClass(name.toString(), Modifier.Keyword.PUBLIC));
        return ChangeSet.empty().writing(config.domainDirectory().resolve(name.sourceFileName()),
                new DefaultPrettyPrinter().print(unit));
    }

    /** Propone una versión editada de una clase existente, impresa en forma canónica (D-004). */
    public ChangeSet edit(ClassName name, Consumer<ClassOrInterfaceDeclaration> edit) {
        return Optional.ofNullable(typesByName.get(name))
                .orElseThrow(() -> new IllegalStateException("La clase " + name + " no está en la foto"))
                .editedWith(edit);
    }

    public DomainSnapshot apply(ChangeSet changes) {
        Map<Path, String> changed = new TreeMap<>(sources);
        changes.applyTo(changed);
        return new DomainSnapshot(config, changed);
    }

    /** Se entrega completa a un compilador, con la versión de Java del dominio. */
    public <T> T compileWith(SnapshotCompiler<T> compiler) {
        Map<String, String> byQualifiedName = new LinkedHashMap<>();
        types.forEach((file, type) -> type.addSourceTo(byQualifiedName, sources.get(file)));
        return compiler.compile(config.javaRelease(), Collections.unmodifiableMap(byQualifiedName));
    }

    private Set<ClassName> classesWhere(Predicate<DomainType> condition) {
        Set<ClassName> found = new LinkedHashSet<>();
        typesByName.forEach((name, type) -> {
            if (condition.test(type)) {
                found.add(name);
            }
        });
        return Collections.unmodifiableSet(found);
    }

    private static Map<Path, DomainType> parse(ProtectedConfig config, Map<Path, String> sources) {
        JavaParser parser = new JavaParser(new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.valueOf("JAVA_" + config.javaRelease()))
                .setPreprocessUnicodeEscapes(true));
        Map<Path, CompilationUnit> units = new LinkedHashMap<>();
        sources.forEach((file, source) -> units.put(file, parsed(parser, file, source)));
        SnapshotTypeSolver.connect(new ArrayList<>(units.values()));
        Map<Path, DomainType> types = new LinkedHashMap<>();
        units.forEach((file, unit) -> types.put(file, new DomainType(file, unit)));
        return Collections.unmodifiableMap(types);
    }

    private static CompilationUnit parsed(JavaParser parser, Path file, String source) {
        ParseResult<CompilationUnit> result = parser.parse(source);
        return result.getResult().filter(unit -> result.isSuccessful()).orElseThrow(() -> new IllegalStateException(
                "El fuente " + file + " del dominio no parsea: " + List.copyOf(result.getProblems())));
    }
}
