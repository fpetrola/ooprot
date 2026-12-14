package com.github.fpetrola.ooprot.workspace;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.ClassSource;
import com.github.fpetrola.ooprot.model.ConceptView;
import com.github.fpetrola.ooprot.model.PackageName;
import com.github.fpetrola.ooprot.model.Selector;
import com.github.fpetrola.ooprot.outcome.RejectedException;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.parser.LocalTypeReading;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.printer.DefaultPrettyPrinter;

/**
 * Un archivo de la foto del dominio: su unidad de compilación parseada, con tipos resueltos contra
 * la foto, y el nombre de su tipo principal (el del archivo). Responde preguntas sobre su código.
 */
final class DomainType {

    private final Path file;
    private final CompilationUnit unit;
    private final Optional<ClassName> name;

    DomainType(Path file, CompilationUnit unit) {
        this.file = file;
        this.unit = unit;
        this.name = classNameOf(file);
    }

    boolean isNamed(ClassName candidate) {
        return name.map(candidate::equals).orElse(false);
    }

    /** Si algún método de este archivo envía {@code selector} a una instancia de {@code receiver}. */
    boolean sends(String receiverQualifiedName, Selector selector) {
        return unit.findAll(MethodCallExpr.class, call -> call.getNameAsString().equals(selector.toString()))
                .stream()
                .anyMatch(call -> resolvedOrRejected(call,
                        () -> call.resolve().declaringType().getQualifiedName()).equals(receiverQualifiedName));
    }

    /**
     * Agrega los lugares de este archivo que le envían {@code selector} a una instancia de la clase (o la usan como
     * referencia a método), como {@code Tipo:línea}: llamadas cuyo método se resuelve en la clase y, sin resolver
     * (falla cerrado), las referencias {@code ::selector} con {@code this}, el nombre de la clase o un receptor que no se
     * puede resolver. Con {@code arity}, solo las llamadas con esa cantidad de argumentos. No cuenta lo que está dentro
     * del método excluido (la recursión del método que se borra). Fase 9, {@code removeMethod}.
     */
    void addSendSitesOf(String receiverQualifiedName, String receiverSimpleName, Selector selector, OptionalInt arity,
            Predicate<Node> excluded, List<String> sites) {
        String label = name.map(ClassName::toString).orElse(file.getFileName().toString());
        unit.findAll(MethodCallExpr.class, call -> call.getNameAsString().equals(selector.toString())
                        && (arity.isEmpty() || call.getArguments().size() == arity.getAsInt()))
                .stream()
                .filter(call -> !excluded.test(call))
                .filter(call -> resolvedOrRejected(call, () -> call.resolve().declaringType().getQualifiedName())
                        .equals(receiverQualifiedName))
                .forEach(call -> sites.add(label + ":" + lineOf(call)));
        unit.findAll(com.github.javaparser.ast.expr.MethodReferenceExpr.class, reference -> reference.getIdentifier()
                        .equals(selector.toString()))
                .stream()
                .filter(reference -> !excluded.test(reference))
                .filter(reference -> referencesReceiver(reference, receiverQualifiedName, receiverSimpleName))
                .forEach(reference -> sites.add(label + ":" + lineOf(reference)));
    }

    private boolean referencesReceiver(com.github.javaparser.ast.expr.MethodReferenceExpr reference, String qualified,
            String simple) {
        com.github.javaparser.ast.expr.Expression scope = reference.getScope();
        if (scope.isThisExpr() || scope.isSuperExpr()) {
            return qualifiedName().map(qualified::equals).orElse(true);
        }
        if (scope.isTypeExpr()) {
            return scope.asTypeExpr().getType().asString().replaceAll(".*\\.", "").equals(simple);
        }
        try {
            return scope.calculateResolvedType().describe().equals(qualified);
        } catch (RuntimeException e) {
            return true;
        }
    }

    /**
     * Agrega las construcciones de la clase en este archivo que no son un {@code new} reescribible
     * ({@code Clase::new}, una subclase anónima, una subclase y su {@code super(...)}), como {@code Tipo:línea}.
     */
    void addUnsupportedConstructionsOf(ClassName constructed, List<String> sites) {
        String simpleName = constructed.toString();
        String label = name.map(ClassName::toString).orElse(file.getFileName().toString());
        unit.findAll(com.github.javaparser.ast.expr.MethodReferenceExpr.class, reference -> reference.getIdentifier()
                        .equals("new") && reference.getScope().toString().replaceAll(".*\\.", "").equals(simpleName))
                .forEach(reference -> sites.add(label + ":" + lineOf(reference)));
        unit.findAll(ObjectCreationExpr.class, creation -> creation.getAnonymousClassBody().isPresent()
                        && creation.getType().getNameAsString().equals(simpleName))
                .forEach(creation -> sites.add(label + ":" + lineOf(creation)));
        unit.findAll(ClassOrInterfaceDeclaration.class, declaration -> declaration.getExtendedTypes().stream()
                        .anyMatch(extended -> extended.getNameAsString().equals(simpleName)))
                .forEach(subclass -> sites.add(subclass.getNameAsString() + ":" + lineOf(subclass)));
    }

    private static int lineOf(Node node) {
        return node.getBegin().map(position -> position.line).orElse(0);
    }

    /** Si este archivo construye instancias de la clase dada. */
    boolean constructs(ClassName constructed, String qualifiedName) {
        return unit.findAll(ObjectCreationExpr.class, creation -> creation.getType().getNameAsString()
                        .equals(constructed.toString()))
                .stream()
                .anyMatch(creation -> resolvedOrRejected(creation,
                        () -> creation.getType().resolve().asReferenceType().getQualifiedName()).equals(qualifiedName));
    }

    /** Una copia editada del archivo, impresa en forma canónica. La foto no cambia. */
    ChangeSet editedWith(Consumer<TypeDeclaration<?>> edit, MissingImports imports) {
        if (new LocalTypeReading(unit).differsFromSource()) {
            throw new RejectedException(Rejection.of(new RuleId("BODY_SUBSET"), "El archivo " + file + " declara enums o"
                            + " interfaces locales: el analizador lo lee reubicándolos (D-052) y una escritura imprimiría esa"
                            + " lectura en lugar del texto.")
                    .withSubcode("LOCAL_CLASS")
                    .withEvidence(Map.of("file", file.toString()))
                    .requiring("Sacar primero los tipos locales del archivo: darles un lugar en el modelo como conceptos,"
                            + " value objects o roles con nombre (defineConcept, defineValueObject, defineRole).")
                    .notValid("editar el archivo por fuera del protocolo"));
        }
        CompilationUnit copy = unit.clone();
        TypeDeclaration<?> declaration = name.flatMap(found -> copy.getTypes().stream()
                        .filter(declared -> declared.getNameAsString().equals(found.toString()))
                        .<TypeDeclaration<?>>map(declared -> declared).findFirst())
                .orElseThrow(() -> new IllegalStateException("El archivo " + file + " no declara un tipo editable"));
        edit.accept(declaration);
        imports.completeIn(copy);
        return ChangeSet.empty().writing(file, new DefaultPrettyPrinter().print(copy));
    }

    /** El borrado del archivo (Fase 9b). */
    ChangeSet deletion() {
        return ChangeSet.empty().deleting(file);
    }

    /** La vista de lectura del tipo principal del archivo, si lo declara. */
    Optional<ConceptView> view() {
        return name.flatMap(found -> packageOf().flatMap(inPackage ->
                mainType().map(declaration -> new ConceptReader(found, inPackage, declaration).view())));
    }

    /**
     * Lo que otra clase del dominio puede usar de este archivo sin nombrarlo (D-051): por cada tipo
     * (principal y anidados) su clase de tipo, estereotipo y supertipos, sus mensajes no privados con
     * parámetros y retorno, y sus campos no privados con su tipo, tal como están escritos.
     */
    Optional<List<String>> contract() {
        return mainType().map(main -> {
            List<String> contract = new ArrayList<>();
            main.walk(TypeDeclaration.class, raw -> {
                TypeDeclaration<?> type = raw;
                contract.add("type " + type.getNameAsString() + " " + type.getClass().getSimpleName() + " "
                        + new DeclaredStereotype(type).stereotype()
                        + (type instanceof ClassOrInterfaceDeclaration declaration
                                ? " " + declaration.getExtendedTypes() + " " + declaration.getImplementedTypes() : ""));
                type.getMethods().stream().filter(method -> !method.isPrivate()).forEach(method -> contract.add(
                        type.getNameAsString() + "#" + method.getDeclarationAsString(true, false, false)));
                type.getFields().stream().filter(field -> !field.isPrivate()).forEach(field -> field.getVariables()
                        .forEach(variable -> contract.add(type.getNameAsString() + "." + variable.getNameAsString() + ":"
                                + variable.getTypeAsString() + (field.isStatic() ? " static" : ""))));
            });
            return List.copyOf(contract);
        });
    }

    /** El nombre calificado del tipo principal. */
    Optional<String> qualifiedName() {
        return name.map(found -> found.qualifiedIn(packageName()));
    }

    /** El texto del archivo, tal como está en la foto, con el nombre calificado de su clase. */
    Optional<ClassSource> sourceFrom(Map<Path, String> sources) {
        return qualifiedName().map(qualified -> new ClassSource(qualified, sources.get(file)));
    }

    /** Lo que responde el inspector sobre el tipo principal del archivo, si lo declara. */
    <T> Optional<T> inspectedBy(TypeInspector<T> inspector) {
        return mainType().map(inspector::inspect);
    }

    /** Agrega el fuente bajo el nombre calificado de su tipo principal, para compilar. */
    void addSourceTo(Map<String, String> sourcesByQualifiedName, String source) {
        name.ifPresent(found -> sourcesByQualifiedName.put(found.qualifiedIn(packageName()), source));
    }

    void addTo(Map<ClassName, List<DomainType>> byName) {
        name.ifPresent(found -> byName.computeIfAbsent(found, unused -> new ArrayList<>()).add(this));
    }

    /** Si el código del archivo nombra alguna de esas clases (como tipo o como nombre). */
    boolean mentionsAny(Set<ClassName> names) {
        Set<String> simpleNames = new HashSet<>();
        names.forEach(candidate -> simpleNames.add(candidate.toString()));
        return !unit.findAll(ClassOrInterfaceType.class, type -> simpleNames.contains(type.getNameAsString())).isEmpty()
                || !unit.findAll(NameExpr.class, expression -> simpleNames.contains(expression.getNameAsString())).isEmpty();
    }

    /** Los nombres simples de los tipos que declara el archivo (el principal y los anidados). */
    Set<String> declaredNames() {
        Set<String> names = new java.util.LinkedHashSet<>();
        unit.findAll(TypeDeclaration.class).forEach(declared -> names.add(declared.getNameAsString()));
        return names;
    }

    /**
     * Agrega cada lugar de este archivo que nombra alguno de esos tipos (como tipo, como nombre o en un import), como
     * {@code Tipo:línea}, por nombre simple y sin resolver (falla cerrado). Tramo 12b, {@code removeClass}.
     */
    void addReferenceSitesOf(Set<String> simpleNames, List<String> sites) {
        String label = name.map(ClassName::toString).orElse(file.getFileName().toString());
        Set<Integer> lines = new java.util.TreeSet<>();
        unit.findAll(ClassOrInterfaceType.class, type -> simpleNames.contains(type.getNameAsString()))
                .forEach(type -> lines.add(lineOf(type)));
        unit.findAll(NameExpr.class, expression -> simpleNames.contains(expression.getNameAsString()))
                .forEach(expression -> lines.add(lineOf(expression)));
        unit.getImports().stream().filter(imported -> java.util.Arrays.stream(imported.getNameAsString().split("\\."))
                        .anyMatch(simpleNames::contains))
                .forEach(imported -> lines.add(lineOf(imported)));
        lines.forEach(line -> sites.add(label + ":" + line));
    }

    /** Agrega los tipos de este archivo que implementan el rol o lo extienden, por nombre simple (tramo 12b). */
    void addImplementorsOf(String role, List<String> implementors) {
        unit.findAll(ClassOrInterfaceDeclaration.class).forEach(declaration -> {
            if (declaration.getImplementedTypes().stream().anyMatch(type -> type.getNameAsString().equals(role))
                    || declaration.getExtendedTypes().stream().anyMatch(type -> type.getNameAsString().equals(role))) {
                implementors.add(declaration.getNameAsString());
            }
        });
        unit.findAll(com.github.javaparser.ast.body.EnumDeclaration.class).forEach(declaration -> {
            if (declaration.getImplementedTypes().stream().anyMatch(type -> type.getNameAsString().equals(role))) {
                implementors.add(declaration.getNameAsString());
            }
        });
        unit.findAll(com.github.javaparser.ast.body.RecordDeclaration.class).forEach(declaration -> {
            if (declaration.getImplementedTypes().stream().anyMatch(type -> type.getNameAsString().equals(role))) {
                implementors.add(declaration.getNameAsString());
            }
        });
        unit.findAll(ObjectCreationExpr.class, creation -> creation.getAnonymousClassBody().isPresent()
                        && creation.getType().getNameAsString().equals(role))
                .forEach(creation -> implementors.add(name.map(ClassName::toString).orElse("?") + ":" + lineOf(creation)));
    }

    /** La declaración del tipo principal, para un inspector del modelo. */
    Optional<TypeDeclaration<?>> mainDeclaration() {
        return mainType();
    }

    private Optional<TypeDeclaration<?>> mainType() {
        return name.flatMap(found -> unit.getTypes().stream()
                .filter(declared -> declared.getNameAsString().equals(found.toString()))
                .<TypeDeclaration<?>>map(declared -> declared)
                .findFirst());
    }

    private Optional<PackageName> packageOf() {
        return unit.getPackageDeclaration().map(declaration -> new PackageName(declaration.getNameAsString()));
    }

    private String packageName() {
        return unit.getPackageDeclaration().map(declaration -> declaration.getNameAsString()).orElse("");
    }

    private String resolvedOrRejected(Node node, Supplier<String> resolution) {
        try {
            return resolution.get();
        } catch (RuntimeException e) {
            throw new RejectedException(Rejection.of(RuleId.UNRESOLVED_TYPE,
                            "No se pudo resolver el tipo de '" + node + "'; sin tipos resueltos no se puede decidir.")
                    .withEvidence(Map.of(
                            "class", name.map(found -> found.qualifiedIn(packageName())).orElse(file.toString()),
                            "line", node.getBegin().map(position -> position.line).orElse(0),
                            "expression", node.toString()))
                    .requiring("Declarar o corregir el tipo que falta con las operaciones del protocolo.")
                    .notValid("usar tipos que no existen en el dominio ni en el JDK"));
        }
    }

    /** El nombre de la clase que declara un archivo, por su nombre de archivo. */
    static Optional<ClassName> classNameOf(Path file) {
        String fileName = file.getFileName().toString();
        try {
            return Optional.of(new ClassName(fileName.substring(0, fileName.length() - ".java".length())));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
