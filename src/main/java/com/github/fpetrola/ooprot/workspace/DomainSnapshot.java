package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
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
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.SnapshotTypeSolver;
import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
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
    private final Map<ClassName, List<DomainType>> typesByName;
    private final OutsideSources outside;

    private DomainSnapshot(ProtectedConfig config, Map<Path, String> sources, OutsideSources outside) {
        this.config = config;
        this.outside = outside;
        this.sources = Collections.unmodifiableMap(new TreeMap<>(sources));
        this.types = parse(config, this.sources);
        Map<ClassName, List<DomainType>> byName = new LinkedHashMap<>();
        types.values().forEach(type -> type.addTo(byName));
        this.typesByName = Collections.unmodifiableMap(byName);
    }

    /** Arma la foto con los fuentes dados (rutas relativas a la raíz del workspace). */
    static DomainSnapshot of(ProtectedConfig config, Map<Path, String> sources) {
        return new DomainSnapshot(config, sources, new OutsideSources(Map.of(), config.javaRelease()));
    }

    /** Arma la foto con los fuentes del dominio y los de afuera (que solo se leen). */
    static DomainSnapshot of(ProtectedConfig config, Map<Path, String> sources, Map<Path, String> outsideSources) {
        return new DomainSnapshot(config, sources, new OutsideSources(outsideSources, config.javaRelease()));
    }

    public boolean contains(ClassName name) {
        return typesByName.containsKey(name);
    }

    /** Cada tipo del dominio como vista de lectura, en el orden de sus archivos. */
    public List<ConceptView> concepts() {
        return types.values().stream().map(DomainType::view).flatMap(Optional::stream).toList();
    }

    /**
     * El nombre calificado de una clase del dominio, o vacío si no está en la foto. Si el nombre simple
     * está en más de un subpaquete, rechaza con {@code INVALID_INPUT/AMBIGUOUS_CLASS_NAME} (D-045).
     */
    public Optional<String> qualifiedNameOf(ClassName name) {
        return typeNamed(name).flatMap(DomainType::qualifiedName);
    }

    /** El texto de una clase del dominio tal como está en la foto, o vacío si no está. Ambiguo: rechaza (D-045). */
    public Optional<ClassSource> sourceOf(ClassName name) {
        return typeNamed(name).flatMap(type -> type.sourceFrom(sources));
    }

    /** Si el paquete es el de dominio o uno de sus subpaquetes. */
    public boolean governs(PackageName packageName) {
        return packageName.isWithin(new PackageName(config.domainPackage()));
    }

    /** Los roles aprobados como puertos en la config protegida ({@code roles.approvedPorts}), por nombre simple (Fase 9). */
    public List<String> approvedPorts() {
        return config.approvedPorts();
    }

    /** Si el rol está aprobado como puerto: puede tener menos de dos implementadores en el dominio. */
    public boolean isApprovedPort(ClassName role) {
        return config.approvedPorts().contains(role.toString());
    }

    /** Los umbrales y léxicos de las reglas de la config protegida (Fase 9b: los nombres de los estados pasan por NAMING). */
    public com.github.fpetrola.ooprot.config.RuleSettings ruleSettings() {
        return config.ruleSettings();
    }

    /** Los nombres simples de las clases del dominio, en el orden de sus archivos (Fase 9b). */
    public List<ClassName> classNames() {
        return List.copyOf(typesByName.keySet());
    }

    /** Lo que responde el inspector sobre la declaración de una clase, o vacío si no está en la foto. Ambiguo: rechaza (D-045). */
    public <T> Optional<T> inspect(ClassName name, TypeInspector<T> inspector) {
        return typeNamed(name).flatMap(type -> type.inspectedBy(inspector));
    }

    /**
     * Lo que responde el inspector sobre cada clase de esta foto afectada por el conjunto de cambios, por
     * nombre calificado: las que el conjunto toca y las que dependen de ellas (nombran a una clase tocada
     * en su código, también a una borrada). Es el alcance de las reglas en una escritura.
     */
    public <T> Map<String, T> inspectAffected(ChangeSet changes, TypeInspector<T> inspector) {
        return inspectWhere(changes, inspector, true, true);
    }

    /** Lo que responde el inspector sobre las clases de los archivos que toca el cambio. */
    public <T> Map<String, T> inspectTouched(ChangeSet changes, TypeInspector<T> inspector) {
        return inspectWhere(changes, inspector, true, false);
    }

    /** Lo que responde el inspector sobre las clases que no toca el cambio pero nombran a alguna tocada. */
    public <T> Map<String, T> inspectMentioning(ChangeSet changes, TypeInspector<T> inspector) {
        return inspectWhere(changes, inspector, false, true);
    }

    private <T> Map<String, T> inspectWhere(ChangeSet changes, TypeInspector<T> inspector, boolean touchedOnes,
            boolean mentioningOnes) {
        Set<Path> touched = new LinkedHashSet<>();
        changes.forEachChange(change -> touched.add(change.file()));
        Set<ClassName> touchedNames = new LinkedHashSet<>();
        touched.forEach(file -> DomainType.classNameOf(file).ifPresent(touchedNames::add));
        Map<String, T> inspected = new LinkedHashMap<>();
        types.forEach((file, type) -> {
            boolean isTouched = touched.contains(file);
            if (touchedOnes && isTouched || mentioningOnes && !isTouched && type.mentionsAny(touchedNames)) {
                type.qualifiedName().ifPresent(qualified ->
                        type.inspectedBy(inspector).ifPresent(answer -> inspected.put(qualified, answer)));
            }
        });
        return Collections.unmodifiableMap(inspected);
    }

    /**
     * Las clases que no alcanza {@link #inspectAffected(ChangeSet, TypeInspector)} pero pueden depender
     * de una tocada por una cadena de mensajes sin nombrarla: todas las demás, si el conjunto cambia el
     * contrato de una clase tocada respecto de la foto de partida (su estereotipo, su clase de tipo, sus
     * supertipos, sus mensajes no privados con su tipo de retorno y los tipos de sus campos no privados,
     * también de sus tipos anidados); ninguna si no lo cambia (E-068, D-051).
     */
    public <T> Map<String, T> inspectContractDependents(DomainSnapshot before, ChangeSet changes, TypeInspector<T> inspector) {
        Set<Path> touched = new LinkedHashSet<>();
        changes.forEachChange(change -> touched.add(change.file()));
        boolean contractChanged = touched.stream().anyMatch(file -> before.contractOf(file).isPresent()
                && contractOf(file).isPresent() && !before.contractOf(file).equals(contractOf(file)));
        Set<String> affected = inspectAffected(changes, type -> true).keySet();
        Map<String, T> inspected = new LinkedHashMap<>();
        if (contractChanged) {
            types.values().forEach(type -> type.qualifiedName().filter(qualified -> !affected.contains(qualified))
                    .ifPresent(qualified -> type.inspectedBy(inspector).ifPresent(answer -> inspected.put(qualified, answer))));
        }
        return Collections.unmodifiableMap(inspected);
    }

    /** Los nombres calificados de los tipos principales del dominio, en orden alfabético. */
    public List<String> qualifiedNames() {
        return types.values().stream().map(DomainType::qualifiedName).flatMap(Optional::stream).sorted().distinct().toList();
    }

    /** Lo que responde el inspector sobre las clases de esta foto con esos nombres calificados. */
    public <T> Map<String, T> inspectQualified(Collection<String> qualifiedNames, TypeInspector<T> inspector) {
        Map<String, T> inspected = new LinkedHashMap<>();
        types.values().forEach(type -> type.qualifiedName().filter(qualifiedNames::contains)
                .ifPresent(qualified -> type.inspectedBy(inspector).ifPresent(answer -> inspected.put(qualified, answer))));
        return Collections.unmodifiableMap(inspected);
    }

    private Optional<List<String>> contractOf(Path file) {
        return Optional.ofNullable(types.get(file)).flatMap(DomainType::contract);
    }

    /** Lo que responde el inspector sobre todas las declaraciones principales del dominio, en el orden de sus archivos. */
    public <T> T inspectModel(ModelInspector<T> inspector) {
        return inspector.inspect(types.values().stream().map(DomainType::mainDeclaration).flatMap(Optional::stream)
                .toList());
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

    /**
     * Los lugares que le envían {@code selector} a instancias de la clase, en el dominio ({@code Clase:línea}, con tipos
     * resueltos) y fuera de él ({@code archivo:línea}, por nombre: falla cerrado). Con {@code arity}, solo las llamadas
     * con esa cantidad de argumentos. No cuenta lo que está dentro de un nodo excluido (el método que se borra). Fase 9.
     */
    public List<String> sendSitesOf(ClassName receiver, Selector selector, java.util.OptionalInt arity,
            Predicate<com.github.javaparser.ast.Node> excluded) {
        String qualifiedReceiver = qualifiedNameOf(receiver).orElse(receiver.qualifiedIn(config.domainPackage()));
        List<String> sites = new ArrayList<>();
        types.values().forEach(type -> type.addSendSitesOf(qualifiedReceiver, receiver.toString(), selector, arity, excluded,
                sites));
        sites.addAll(outside.sendSitesOf(receiver.toString(), selector.toString(), arity));
        return List.copyOf(sites);
    }

    /**
     * Los lugares fuera del paquete de dominio que envían {@code selector} con esa aridad, como {@code archivo:línea}, por
     * nombre y sin resolver (falla cerrado): {@code replacePrimitiveWithObject}, D-153.
     */
    public List<String> outsideSendSitesOf(String selector, java.util.OptionalInt arity) {
        return outside.sendSitesOf("", selector, arity);
    }

    /**
     * Los lugares fuera del paquete de dominio que usan miembros estáticos de la clase ({@code Clase.CONSTANTE},
     * {@code Clase.metodo(...)}), la construyen ({@code new Clase(}, {@code Clase::new}), le envían alguno de los
     * selectores dados ({@code .selector(}, {@code ::selector}), la importan (también estáticamente) o la nombran como tipo;
     * como {@code archivo:línea}, por nombre simple y sin resolver (falla cerrado). Un archivo que no parsea se lista entero.
     * Fase 9b, {@code replaceTypeCodeWithState}.
     */
    public List<String> outsideUsesOf(ClassName type, Set<String> selectors) {
        return outside.usesOf(type.toString(), selectors);
    }

    /**
     * Los lugares fuera del paquete de dominio que implementan el rol o pueden hacerlo con una lambda, como
     * {@code archivo:línea} (Fase 9b, {@code replaceConditionalWithPolymorphism}; falla cerrado).
     */
    public List<String> outsideImplementorsOf(java.util.Set<String> roleNames, boolean functional) {
        return outside.implementorsOf(roleNames, functional);
    }

    /**
     * Los lugares de todo {@code src/} que nombran la clase o alguno de sus tipos anidados, salvo su propio archivo: en el
     * dominio como {@code Clase:línea}, fuera de él como {@code archivo:línea}. Por nombre simple y sin resolver (falla
     * cerrado). Tramo 12b, {@code removeClass} y la alcanzabilidad de {@code validateSession}.
     */
    public List<String> referenceSitesOf(ClassName name) {
        Optional<DomainType> own = typeNamed(name);
        Set<String> names = own.map(DomainType::declaredNames).orElse(Set.of(name.toString()));
        List<String> sites = new ArrayList<>();
        types.values().stream().filter(type -> own.map(found -> found != type).orElse(true))
                .forEach(type -> type.addReferenceSitesOf(names, sites));
        names.forEach(simple -> outside.usesOf(simple, Set.of()).stream().filter(site -> !sites.contains(site))
                .forEach(sites::add));
        return List.copyOf(sites);
    }

    /** Los tipos del dominio y los lugares de fuera de él que implementan o extienden el rol (tramo 12b). */
    public List<String> implementorsOf(ClassName role) {
        List<String> implementors = new ArrayList<>();
        types.values().forEach(type -> type.addImplementorsOf(role.toString(), implementors));
        implementors.addAll(outside.implementorsOf(Set.of(role.toString()), false));
        return List.copyOf(implementors);
    }

    /**
     * {@code UNREACHABLE/CONCEPT} (D-165, tramo 12c): de esas clases (por nombre calificado), las que nadie construye ni
     * nombra fuera de su propia declaración, en todo {@code src/}. Los roles y las clases con {@code main} no cuentan. Ante
     * la duda (un nombre ambiguo), no se marca: es una señal y no tiene falsos positivos.
     */
    public List<String> unreachableConcepts(Collection<String> qualifiedNames) {
        Set<String> wanted = Set.copyOf(qualifiedNames);
        List<String> unreachable = new ArrayList<>();
        types.values().forEach(type -> type.qualifiedName().filter(wanted::contains).ifPresent(qualified -> {
            Optional<TypeDeclaration<?>> main = type.mainDeclaration();
            if (main.isEmpty() || isRole(main.get()) || main.get().isAnnotationDeclaration() || hasMain(main.get())) {
                return;
            }
            try {
                if (referenceSitesOf(new ClassName(main.get().getNameAsString())).isEmpty()) {
                    unreachable.add(qualified);
                }
            } catch (RejectedException | IllegalArgumentException e) {
                // Ambiguo o sin nombre de clase válido: no se marca.
            }
        }));
        return unreachable.stream().sorted().toList();
    }

    /**
     * {@code UNREACHABLE/MESSAGE} (D-165, tramo 12c): de esas clases (salvo las inalcanzables), los métodos públicos sin
     * emisores en todo {@code src/} (como {@code removeMethod}: en el dominio con tipos resueltos, fuera por selector y
     * aridad), que no cumplen un mensaje de un rol o supertipo del dominio, no redefinen uno de {@code Object} ni llevan
     * {@code @Override}. Una clase con un supertipo fuera del dominio no se mira (no se sabe qué mensajes cumple), y un
     * envío que no se puede resolver cuenta como emisor: es una señal y no tiene falsos positivos.
     */
    public Map<String, List<String>> unreachableMessages(Collection<String> qualifiedNames) {
        Set<String> concepts = Set.copyOf(unreachableConcepts(qualifiedNames));
        Set<String> wanted = Set.copyOf(qualifiedNames);
        Map<String, List<String>> unreachable = new TreeMap<>();
        types.values().forEach(type -> type.qualifiedName().filter(wanted::contains)
                .filter(qualified -> !concepts.contains(qualified)).ifPresent(qualified -> type.mainDeclaration()
                        .filter(main -> !isRole(main) && !main.isAnnotationDeclaration())
                        .flatMap(this::inheritedSignatures)
                        .ifPresent(inherited -> {
                            List<String> messages = unreachableMessagesOf(type.mainDeclaration().get(), inherited);
                            if (!messages.isEmpty()) {
                                unreachable.put(qualified, messages);
                            }
                        })));
        return Collections.unmodifiableMap(unreachable);
    }

    private static final Set<String> OBJECT_METHODS = Set.of("equals/1", "hashCode/0", "toString/0", "clone/0",
            "finalize/0", "compareTo/1");

    private List<String> unreachableMessagesOf(TypeDeclaration<?> main, Set<String> inherited) {
        List<String> messages = new ArrayList<>();
        ClassName owner = new ClassName(main.getNameAsString());
        for (com.github.javaparser.ast.body.MethodDeclaration method : main.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (!method.isPublic() || method.getAnnotationByName("Override").isPresent()
                    || OBJECT_METHODS.contains(signature) || inherited.contains(signature)
                    || method.getNameAsString().equals("main")) {
                continue;
            }
            try {
                List<String> sites = sendSitesOf(owner, new Selector(method.getNameAsString()),
                        java.util.OptionalInt.of(method.getParameters().size()),
                        node -> node.findAncestor(com.github.javaparser.ast.body.MethodDeclaration.class)
                                .filter(enclosing -> enclosing == method).isPresent());
                if (sites.isEmpty()) {
                    messages.add(signature);
                }
            } catch (RejectedException | IllegalArgumentException e) {
                // Un envío sin resolver o un nombre ambiguo cuenta como emisor.
            }
        }
        return messages;
    }

    /**
     * Las firmas ({@code selector/aridad}) que declaran los supertipos del dominio de la clase, transitivamente; vacío
     * (sin respuesta) si algún supertipo está fuera del dominio.
     */
    private Optional<Set<String>> inheritedSignatures(TypeDeclaration<?> type) {
        Set<String> signatures = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        List<TypeDeclaration<?>> pending = new ArrayList<>(List.of(type));
        while (!pending.isEmpty()) {
            TypeDeclaration<?> current = pending.removeFirst();
            List<com.github.javaparser.ast.type.ClassOrInterfaceType> supertypes = new ArrayList<>();
            if (current instanceof com.github.javaparser.ast.nodeTypes.NodeWithImplements<?> implementing) {
                supertypes.addAll(implementing.getImplementedTypes());
            }
            if (current instanceof com.github.javaparser.ast.nodeTypes.NodeWithExtends<?> extending) {
                supertypes.addAll(extending.getExtendedTypes());
            }
            for (com.github.javaparser.ast.type.ClassOrInterfaceType supertype : supertypes) {
                String name = supertype.getNameAsString();
                if (!visited.add(name)) {
                    continue;
                }
                Optional<TypeDeclaration<?>> declared;
                try {
                    declared = typeNamed(new ClassName(name)).flatMap(DomainType::mainDeclaration);
                } catch (RejectedException | IllegalArgumentException e) {
                    return Optional.empty();
                }
                if (declared.isEmpty()) {
                    return Optional.empty();
                }
                declared.get().getMethods().forEach(method -> signatures.add(method.getNameAsString() + "/"
                        + method.getParameters().size()));
                pending.add(declared.get());
            }
        }
        return Optional.of(signatures);
    }

    private static boolean isRole(TypeDeclaration<?> type) {
        return type instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
    }

    private static boolean hasMain(TypeDeclaration<?> type) {
        return type.getMethods().stream().anyMatch(method -> method.isStatic() && method.getNameAsString().equals("main"));
    }

    /** Propone borrar el archivo de una clase del dominio (Fase 9b). */
    public ChangeSet deleting(ClassName name) {
        return typeNamed(name).map(DomainType::deletion)
                .orElseThrow(() -> new IllegalStateException("La clase " + name + " no está en la foto"));
    }

    /**
     * Los lugares fuera del paquete de dominio (aplicación, tests) que construyen la clase: {@code new Clase(}
     * o {@code Clase::new}, como {@code archivo:línea}. Se comparan por nombre simple (falla cerrado).
     */
    public List<String> constructionSitesOutsideDomain(ClassName constructed) {
        return outside.constructionSitesOf(constructed.toString());
    }

    /**
     * Las construcciones de la clase en el dominio que una reescritura de {@code new} no alcanza:
     * {@code Clase::new}, subclases anónimas ({@code new Clase(...) { }}) y subclases que llaman a
     * {@code super(...)}, como {@code Clase:línea}.
     */
    public List<String> unsupportedConstructionsOf(ClassName constructed) {
        List<String> sites = new ArrayList<>();
        types.values().forEach(type -> type.addUnsupportedConstructionsOf(constructed, sites));
        return sites;
    }

    public Set<ClassName> constructionSitesOf(ClassName constructed) {
        String qualifiedName = qualifiedNameOf(constructed).orElse(constructed.qualifiedIn(config.domainPackage()));
        return classesWhere(type -> type.constructs(constructed, qualifiedName));
    }

    /** Propone una clase nueva y pública en el paquete de dominio, con la forma que le dé {@code shape}. */
    public ChangeSet newClass(ClassName name, Consumer<ClassOrInterfaceDeclaration> shape) {
        return newClass(new PackageName(config.domainPackage()), name, shape);
    }

    /**
     * Propone una clase nueva y pública en un paquete gobernado (el de dominio o un subpaquete), con la
     * forma que le dé {@code shape} y los imports que le falten (D-057).
     */
    public ChangeSet newClass(PackageName packageName, ClassName name, Consumer<ClassOrInterfaceDeclaration> shape) {
        if (!governs(packageName)) {
            throw new IllegalArgumentException("El paquete " + packageName + " no es del dominio");
        }
        CompilationUnit unit = new CompilationUnit(packageName.toString());
        shape.accept(unit.addClass(name.toString(), Modifier.Keyword.PUBLIC));
        missingImports().completeIn(unit);
        String relative = packageName.toString().substring(config.domainPackage().length()).replace('.', '/');
        Path directory = relative.isEmpty() ? config.domainDirectory()
                : config.domainDirectory().resolve(relative.substring(1));
        return ChangeSet.empty().writing(directory.resolve(name.sourceFileName()), new DefaultPrettyPrinter().print(unit));
    }

    /**
     * Propone una versión editada de un tipo existente (clase, interfaz, record o enum), con los imports que
     * le falten, impresa en forma canónica (D-004, D-057). Un archivo leído con tipos locales reubicados se
     * rechaza (D-052).
     */
    public ChangeSet edit(ClassName name, Consumer<TypeDeclaration<?>> edit) {
        return typeNamed(name)
                .orElseThrow(() -> new IllegalStateException("La clase " + name + " no está en la foto"))
                .editedWith(edit, missingImports());
    }

    private MissingImports missingImports() {
        Map<String, String> qualified = new LinkedHashMap<>();
        typesByName.forEach((simple, named) -> named.stream().findFirst().flatMap(DomainType::qualifiedName)
                .ifPresent(name -> qualified.put(simple.toString(), name)));
        return new MissingImports(qualified);
    }

    public DomainSnapshot apply(ChangeSet changes) {
        Map<Path, String> changed = new TreeMap<>(sources);
        changes.applyTo(changed);
        return new DomainSnapshot(config, changed, outside);
    }

    /** Se entrega completa a un compilador, con la versión de Java del dominio. */
    public <T> T compileWith(SnapshotCompiler<T> compiler) {
        Map<String, String> byQualifiedName = new LinkedHashMap<>();
        types.forEach((file, type) -> type.addSourceTo(byQualifiedName, sources.get(file)));
        return compiler.compile(config.javaRelease(), Collections.unmodifiableMap(byQualifiedName));
    }

    private Set<ClassName> classesWhere(Predicate<DomainType> condition) {
        Set<ClassName> found = new LinkedHashSet<>();
        typesByName.forEach((name, named) -> {
            if (named.stream().anyMatch(condition)) {
                found.add(name);
            }
        });
        return Collections.unmodifiableSet(found);
    }

    /** El tipo con ese nombre simple; si hay más de uno (en distintos subpaquetes), es ambiguo y rechaza (D-045). */
    private Optional<DomainType> typeNamed(ClassName name) {
        List<DomainType> named = typesByName.getOrDefault(name, List.of());
        if (named.size() > 1) {
            List<String> candidates = named.stream().map(DomainType::qualifiedName).flatMap(Optional::stream).sorted().toList();
            throw new RejectedException(Rejection.of(RuleId.INVALID_INPUT, "El nombre simple '" + name
                            + "' está en más de un paquete del dominio: " + String.join(", ", candidates) + ".")
                    .withSubcode("AMBIGUOUS_CLASS_NAME")
                    .withEvidence(Map.of("class", name.toString(), "candidates", candidates))
                    .requiring("Pedir revisión humana con escalate: dos clases del dominio no pueden compartir el nombre"
                            + " simple (NAMING/DUPLICATE_SIMPLE_NAME) y el protocolo las nombra por nombre simple.")
                    .notValid("usar nombres calificados o rutas", "borrar una de las clases por fuera del protocolo"));
        }
        return named.stream().findFirst();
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
        return new LocalTypeDeclarations(parser).read(file, source);
    }
}
