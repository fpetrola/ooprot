package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import com.github.fpetrola.ooprot.config.RuleSettings;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Comparison;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Hole;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.HoleKind;
import com.github.fpetrola.ooprot.rules.design.CloneNormalizer.Step;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * {@code PARAMETERIZABLE_CLONES} (D-162, D-163, tramo 12e, E-170, E-171): hermanas del dominio que son iguales salvo un
 * dato. Determinística, {@code error} desde el inicio (decisión del usuario 3 del plan). Hermanas: clases concretas que
 * implementan el mismo rol del dominio o extienden la misma clase del dominio, o que sin rol común tienen la misma forma
 * (los mismos mensajes públicos con su aridad y los mismos tipos de campos). Un grupo es una clase de equivalencia de
 * hermanas iguales salvo huecos ({@link CloneNormalizer}) en los mismos lugares, con 2 o más clases y como mucho 2
 * lugares de hueco en total.
 *
 * <p>Exenciones (D-163): las respuestas constantes (todos los miembros con huecos son {@code return <literal o
 * constante>;}: el objeto nulo, un estado que contesta {@code true}/{@code false}, D-104); State y Strategy legítimos no
 * llegan a ser clones (construyen otro tipo, o sus selectores difieren en algo que no es un campo); y los grupos de
 * {@code rules.parameterizableClones.approvedGroups}. Dos estrategias que difieren solo en una constante de negocio sí son
 * clones (P-31 (a)).
 *
 * <p>Se informa una violación por clase del grupo; en una escritura bloquea la que toca una clase que antes no era clon
 * (la segunda clase clon se rechaza al escribirse). Un grupo anterior es deuda que no congela sus clases (D-163, como
 * D-161): una escritura que deja una clase que ya era clon en un grupo se acepta con la deuda como advertencia, para que la
 * salida ({@code redefineMessage} de cada clon a un mensaje unificado y {@code parameterizeClasses}) se pueda recorrer.
 * {@code validateSession} no la tolera.
 *
 * <p><b>Evasión más barata</b>: hacer que la diferencia no sea un hueco de la lista cerrada (construir un tipo distinto
 * por clase, partir un selector en dos segmentos, agregar una sentencia de adorno en una de las clases).
 */
public final class ParameterizableClones implements ModelRule {

    public static final RuleId ID = new RuleId("PARAMETERIZABLE_CLONES");

    /** Subcódigo: todos los huecos son literales o constantes; {@code parameterizeClasses} se aplica directo. */
    public static final String CONSTANT_HOLES = "CONSTANT_HOLES";

    /** Subcódigo: algún hueco es un selector paralelo o un colaborador; antes hace falta el mensaje del receptor. */
    public static final String RECEIVER_HOLES = "RECEIVER_HOLES";

    /** Más lugares de hueco que estos y la variación ya no es "un dato" (plan, 12.4). */
    static final int MAX_HOLES = 2;

    private static final RuleDescription DESCRIPTION = new RuleDescription(ID,
            "Dos o más clases hermanas no son iguales salvo un dato: el dato se recibe al construirse una sola clase.",
            Scope.MODEL, Severity.ERROR, RuleKind.DETERMINISTIC,
            "Hacer que la diferencia no sea un hueco de la lista cerrada de D-162: construir un tipo distinto en cada clase,"
                    + " partir el selector en dos segmentos o agregar una sentencia de adorno en una de las clases.");

    private static final Set<String> PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0");

    private final List<Set<String>> approvedGroups;

    public ParameterizableClones(RuleSettings settings) {
        this.approvedGroups = settings.parameterizableClonesApprovedGroups().stream()
                .map(group -> (Set<String>) new LinkedHashSet<>(Arrays.stream(group.split(",")).map(String::trim)
                        .filter(name -> !name.isEmpty()).toList()))
                .toList();
    }

    /** Un grupo de clones: sus clases (la primera es la referencia) y sus huecos con el valor de cada clase. */
    public record CloneGroup(List<ClassOrInterfaceDeclaration> classes, List<GroupHole> holes) {

        public List<String> names() {
            return classes.stream().map(ClassOrInterfaceDeclaration::getNameAsString).toList();
        }
    }

    /** Un lugar de hueco de un grupo: miembro, camino, tipo y los nodos de cada clase, en el orden del grupo. */
    public record GroupHole(String member, List<Step> path, HoleKind kind, List<Node> nodes) {

        public List<String> values() {
            return nodes.stream().map(Hole::valueOf).toList();
        }

        Map<String, Object> asEvidence(int position) {
            Map<String, Object> evidence = new LinkedHashMap<>();
            evidence.put("method", member);
            evidence.put("position", position);
            evidence.put("kind", kind.toString());
            evidence.put("values", values());
            return evidence;
        }
    }

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        Map<String, InspectedType> files = new LinkedHashMap<>();
        List<TypeDeclaration<?>> declarations = new ArrayList<>();
        model.forEach(file -> {
            TypeDeclaration<?> main = file.declaredTypes().getFirst();
            declarations.add(main);
            files.put(main.getNameAsString(), file);
        });
        List<Violation> violations = new ArrayList<>();
        for (CloneGroup group : groups(declarations)) {
            if (approved(group)) {
                continue;
            }
            for (ClassOrInterfaceDeclaration clone : group.classes()) {
                violations.add(violation(files.get(clone.getNameAsString()), group));
            }
        }
        return violations;
    }

    /** Los grupos de clones del dominio que superan el umbral y no están exentos (sin mirar los aprobados). */
    public static List<CloneGroup> groups(List<? extends TypeDeclaration<?>> declarations) {
        CloneNormalizer normalizer = new CloneNormalizer(declarations);
        Set<String> domainNames = new LinkedHashSet<>();
        declarations.forEach(type -> domainNames.add(type.getNameAsString()));
        Map<String, List<ClassOrInterfaceDeclaration>> buckets = new LinkedHashMap<>();
        for (TypeDeclaration<?> type : declarations) {
            if (!(type instanceof ClassOrInterfaceDeclaration declaration) || declaration.isInterface()
                    || declaration.isAbstract()) {
                continue;
            }
            List<ClassOrInterfaceType> supertypes = new ArrayList<>(declaration.getImplementedTypes());
            supertypes.addAll(declaration.getExtendedTypes());
            supertypes.stream().map(ClassOrInterfaceType::getNameAsString).filter(domainNames::contains)
                    .forEach(name -> buckets.computeIfAbsent("role:" + name, unused -> new ArrayList<>()).add(declaration));
            shape(declaration).ifPresent(shape -> buckets.computeIfAbsent(shape, unused -> new ArrayList<>())
                    .add(declaration));
        }
        List<CloneGroup> groups = new ArrayList<>();
        Set<Set<String>> seen = new LinkedHashSet<>();
        for (List<ClassOrInterfaceDeclaration> bucket : buckets.values()) {
            for (CloneGroup group : cluster(normalizer, bucket)) {
                if (seen.add(new TreeSet<>(group.names()))) {
                    groups.add(group);
                }
            }
        }
        return groups;
    }

    /**
     * El grupo exacto que forman esas clases, si son clones entre sí (sin umbral ni exenciones): para
     * {@code parameterizeClasses}. Si no, la primera diferencia que no es hueco.
     */
    public static GroupOrDifference exactGroup(List<? extends TypeDeclaration<?>> model,
            List<ClassOrInterfaceDeclaration> classes) {
        CloneNormalizer normalizer = new CloneNormalizer(model);
        ClassOrInterfaceDeclaration reference = classes.getFirst();
        Map<String, GroupHole> holes = new LinkedHashMap<>();
        for (int index = 1; index < classes.size(); index++) {
            Comparison comparison = normalizer.compare(reference, classes.get(index));
            if (!comparison.isClone()) {
                return new GroupOrDifference(Optional.empty(), reference.getNameAsString() + " y "
                        + classes.get(index).getNameAsString() + ": " + comparison.difference().orElseThrow());
            }
            if (!absorb(holes, comparison, index, classes.size())) {
                return new GroupOrDifference(Optional.empty(), reference.getNameAsString() + " y "
                        + classes.get(index).getNameAsString() + ": un lugar de hueco es de otro tipo en cada par");
            }
        }
        return new GroupOrDifference(Optional.of(new CloneGroup(List.copyOf(classes), ordered(reference, holes))), "");
    }

    /** El grupo, o la primera diferencia que no es hueco. */
    public record GroupOrDifference(Optional<CloneGroup> group, String difference) {
    }

    private static List<CloneGroup> cluster(CloneNormalizer normalizer, List<ClassOrInterfaceDeclaration> bucket) {
        List<CloneGroup> groups = new ArrayList<>();
        List<ClassOrInterfaceDeclaration> pending = new ArrayList<>(bucket);
        while (pending.size() >= 2) {
            ClassOrInterfaceDeclaration reference = pending.removeFirst();
            List<ClassOrInterfaceDeclaration> members = new ArrayList<>(List.of(reference));
            Map<String, GroupHole> holes = new LinkedHashMap<>();
            for (ClassOrInterfaceDeclaration candidate : List.copyOf(pending)) {
                Comparison comparison = normalizer.compare(reference, candidate);
                if (!comparison.isClone()) {
                    continue;
                }
                Map<String, GroupHole> attempt = new LinkedHashMap<>(holes);
                if (!absorb(attempt, comparison, members.size(), members.size() + 1) || attempt.size() > MAX_HOLES) {
                    continue;
                }
                holes = extendNodes(attempt, reference, members.size() + 1);
                members.add(candidate);
                pending.remove(candidate);
            }
            if (members.size() >= 2 && !holes.isEmpty()) {
                CloneGroup group = new CloneGroup(members, ordered(reference, completed(holes, members.size())));
                if (!constantAnswers(group)) {
                    groups.add(group);
                }
            }
        }
        return groups;
    }

    /**
     * Agrega los huecos de una comparación (referencia contra la clase {@code index}) al mapa de lugares. Falso si un lugar
     * ya conocido aparece con otro tipo de hueco.
     */
    private static boolean absorb(Map<String, GroupHole> holes, Comparison comparison, int index, int size) {
        for (Hole hole : comparison.holes()) {
            GroupHole known = holes.get(hole.place());
            if (known != null && known.kind() != hole.kind()) {
                return false;
            }
            List<Node> nodes = known == null ? new ArrayList<>() : new ArrayList<>(known.nodes());
            while (nodes.size() < size) {
                nodes.add(null);
            }
            nodes.set(0, hole.left());
            nodes.set(index, hole.right());
            holes.put(hole.place(), new GroupHole(hole.member(), hole.path(), hole.kind(), nodes));
        }
        return true;
    }

    private static Map<String, GroupHole> extendNodes(Map<String, GroupHole> holes, ClassOrInterfaceDeclaration reference,
            int size) {
        Map<String, GroupHole> extended = new LinkedHashMap<>();
        holes.forEach((place, hole) -> {
            List<Node> nodes = new ArrayList<>(hole.nodes());
            while (nodes.size() < size) {
                nodes.add(null);
            }
            extended.put(place, new GroupHole(hole.member(), hole.path(), hole.kind(), nodes));
        });
        return extended;
    }

    /** Donde una clase no difiere de la referencia en un lugar, su valor es el de la referencia. */
    private static Map<String, GroupHole> completed(Map<String, GroupHole> holes, int size) {
        Map<String, GroupHole> completed = new LinkedHashMap<>();
        holes.forEach((place, hole) -> {
            List<Node> nodes = new ArrayList<>(hole.nodes());
            while (nodes.size() < size) {
                nodes.add(null);
            }
            for (int i = 0; i < nodes.size(); i++) {
                if (nodes.get(i) == null) {
                    nodes.set(i, nodes.getFirst());
                }
            }
            completed.put(place, new GroupHole(hole.member(), hole.path(), hole.kind(), nodes));
        });
        return completed;
    }

    private static List<GroupHole> ordered(ClassOrInterfaceDeclaration reference, Map<String, GroupHole> holes) {
        List<String> members = new ArrayList<>();
        reference.getFields().forEach(field -> field.getVariables().forEach(variable -> members.add(variable.getNameAsString())));
        reference.getMembers().forEach(member -> {
            if (member instanceof MethodDeclaration method) {
                members.add(method.getNameAsString() + "/" + method.getParameters().size());
            } else if (member instanceof com.github.javaparser.ast.body.ConstructorDeclaration constructor) {
                members.add("<init>/" + constructor.getParameters().size());
            }
        });
        List<GroupHole> ordered = new ArrayList<>(completed(holes, holes.values().stream()
                .mapToInt(hole -> hole.nodes().size()).max().orElse(0)).values());
        ordered.sort(Comparator.<GroupHole>comparingInt(hole -> members.indexOf(hole.member()))
                .thenComparing(GroupHole::path, CloneNormalizer.PREORDER));
        return List.copyOf(ordered);
    }

    /**
     * D-163: si todos los miembros con huecos son {@code return <literal o constante>;} con el hueco como expresión
     * devuelta, es polimorfismo por respuesta constante (lo trata {@code TYPE_FLAG} del lado del rol), no un clon.
     */
    private static boolean constantAnswers(CloneGroup group) {
        ClassOrInterfaceDeclaration reference = group.classes().getFirst();
        for (GroupHole hole : group.holes()) {
            if (hole.kind() != HoleKind.LITERAL && hole.kind() != HoleKind.CONSTANT) {
                return false;
            }
            Optional<MethodDeclaration> method = reference.getMethods().stream()
                    .filter(candidate -> (candidate.getNameAsString() + "/" + candidate.getParameters().size())
                            .equals(hole.member()))
                    .findFirst();
            boolean answer = method.flatMap(MethodDeclaration::getBody)
                    .filter(body -> body.getStatements().size() == 1 && body.getStatement(0) instanceof ReturnStmt)
                    .flatMap(body -> body.getStatement(0).asReturnStmt().getExpression())
                    .filter(expression -> expression == hole.nodes().getFirst()).isPresent();
            if (!answer) {
                return false;
            }
        }
        return true;
    }

    /** La forma de una clase sin rol común: sus mensajes públicos con aridad y los tipos de sus campos. */
    private static Optional<String> shape(ClassOrInterfaceDeclaration declaration) {
        Set<String> messages = new TreeSet<>();
        declaration.getMethods().stream().filter(MethodDeclaration::isPublic)
                .forEach(method -> messages.add(method.getNameAsString() + "/" + method.getParameters().size()));
        messages.removeAll(PROTOCOL);
        if (messages.isEmpty()) {
            return Optional.empty();
        }
        List<String> fields = new ArrayList<>();
        declaration.getFields().forEach(field -> field.getVariables().forEach(variable -> fields.add(variable.getTypeAsString())));
        fields.sort(null);
        return Optional.of("shape:" + messages + "|" + fields);
    }

    private boolean approved(CloneGroup group) {
        return approvedGroups.stream().anyMatch(approved -> approved.containsAll(group.names()));
    }

    private static Violation violation(InspectedType file, CloneGroup group) {
        List<Map<String, Object>> holes = new ArrayList<>();
        for (int i = 0; i < group.holes().size(); i++) {
            holes.add(group.holes().get(i).asEvidence(i + 1));
        }
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", file.toString());
        evidence.put("group", group.names());
        evidence.put("holes", holes);
        String names = String.join(", ", group.names());
        boolean parallel = group.holes().stream().anyMatch(hole -> hole.kind() == HoleKind.PARALLEL_SELECTOR);
        String parameters = String.join(", ", group.holes().stream().map(hole -> "{\"name\": \"<"
                + hole.kind() + ">\"}").toList());
        boolean constants = group.holes().stream()
                .allMatch(hole -> hole.kind() == HoleKind.LITERAL || hole.kind() == HoleKind.CONSTANT);
        return file.violation(DESCRIPTION, "Las clases " + names + " son iguales salvo " + group.holes().size()
                        + " dato(s) (" + String.join("; ", group.holes().stream().map(hole -> hole.kind() + " en "
                        + hole.member() + ": " + String.join(" / ", hole.values())).toList())
                        + "): lo que cambia entre ellas es un dato, no un comportamiento.", evidence)
                .withSubcode(constants ? CONSTANT_HOLES : RECEIVER_HOLES)
                .requiring("Lo que cambia entre estas clases es un dato: definí una sola clase que lo reciba al construirse"
                        + " (parameterizeClasses con classes [" + names + "], newName y parameters [" + parameters
                        + "] en el orden de evidence.holes)"
                        + (parallel ? ", pero antes, como el hueco es un selector paralelo, definí en el receptor un"
                        + " mensaje que reciba ese dato (defineMessage, por ejemplo matches(Flag, boolean) o"
                        + " loadImmediate(Register)) y redefiní cada clase para usarlo (redefineMessage con intent:"
                        + " refactor)" : "")
                        + ". Si es una variación aprobada por un humano, va en rules.parameterizableClones.approvedGroups.")
                .notValid("agregar una sentencia de adorno en una de las clases", "construir un tipo distinto en cada clase"
                        + " para que no sean iguales", "renombrar el mensaje del receptor para que difiera en dos segmentos")
                .suggesting("parameterizeClasses", names, "Una sola clase que recibe el dato al construirse.");
    }
}
