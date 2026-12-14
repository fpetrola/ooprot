package com.github.fpetrola.ooprot.rules.design;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.SimpleName;
import com.github.javaparser.metamodel.PropertyMetaModel;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * El normalizador de clones (D-162, tramo 12e): compara dos clases (o dos mensajes de una clase) nodo a nodo, con los
 * miembros alineados por {@code selector/aridad} y los campos por posición y tipo, y dice si son iguales salvo
 * <b>huecos</b> de una lista cerrada:
 * <ul>
 * <li>{@code literal}: dos literales del mismo tipo con distinto valor ({@code true} / {@code false});</li>
 * <li>{@code constant}: dos constantes {@code Tipo.NOMBRE} del mismo tipo ({@code Flag.ZERO} / {@code Flag.CARRY});</li>
 * <li>{@code collaborator}: dos campos del mismo tipo del mismo receptor ({@code this.a} / {@code this.b},
 *     {@code cpu.a} / {@code cpu.b});</li>
 * <li>{@code parallel_selector}: el mismo receptor y la misma aridad, con nombres que difieren en un solo segmento
 *     camelCase, y ese segmento nombra un campo o una constante del tipo receptor ({@code loadAImmediate} /
 *     {@code loadBImmediate}, {@code matchesZero} / {@code matchesCarry}).</li>
 * </ul>
 * Cualquier otra diferencia (otro tipo construido, otra estructura, otro número de sentencias, un selector que difiere
 * en más de un segmento o en uno que no nombra un campo) hace que no sean clones, y la comparación la nombra. Los
 * comentarios y el Javadoc no cuentan; el nombre propio de cada clase se lee como el mismo. Ante un tipo que no se puede
 * resolver, no hay hueco (falla hacia "no es clon": la regla no tiene falsos positivos por el analizador). Lo comparten
 * {@code PARAMETERIZABLE_CLONES}, {@code PER_FIELD_MESSAGES} y {@code parameterizeClasses}.
 */
public final class CloneNormalizer {

    /** Los tipos de hueco (D-162). */
    public enum HoleKind {
        LITERAL("literal"),
        CONSTANT("constant"),
        COLLABORATOR("collaborator"),
        PARALLEL_SELECTOR("parallel_selector");

        private final String json;

        HoleKind(String json) {
            this.json = json;
        }

        @Override
        public String toString() {
            return json;
        }
    }

    /** Un paso del camino desde la raíz de un miembro: la propiedad del metamodelo y, si es una lista, el índice. */
    public record Step(int property, int index) {
    }

    /** Un hueco: el miembro, el camino al nodo, el tipo y los dos nodos comparados. */
    public record Hole(String member, List<Step> path, HoleKind kind, Node left, Node right) {

        /** La clave del lugar del hueco ({@code miembro@camino}), igual en todas las clases comparadas con la misma. */
        public String place() {
            return member + "@" + path;
        }

        public String leftValue() {
            return valueOf(left);
        }

        public String rightValue() {
            return valueOf(right);
        }

        static String valueOf(Node node) {
            return node instanceof MethodCallExpr call ? call.getNameAsString() : node.toString();
        }
    }

    /** El resultado de comparar: los huecos en orden, o la primera diferencia que no es hueco. */
    public static final class Comparison {

        private final List<Hole> holes;
        private final String difference;

        private Comparison(List<Hole> holes, String difference) {
            this.holes = List.copyOf(holes);
            this.difference = difference;
        }

        public boolean isClone() {
            return difference == null;
        }

        public List<Hole> holes() {
            return holes;
        }

        /** La primera diferencia que no es hueco (vacía si son clones). */
        public Optional<String> difference() {
            return Optional.ofNullable(difference);
        }
    }

    private static final java.util.regex.Pattern CONSTANT_NAME = java.util.regex.Pattern.compile("[A-Z][A-Z0-9_]*");

    private final Map<String, TypeDeclaration<?>> byQualifiedName = new LinkedHashMap<>();

    /** @param model los tipos del dominio, para leer los campos de un receptor (selector paralelo) */
    public CloneNormalizer(Collection<? extends TypeDeclaration<?>> model) {
        model.forEach(type -> type.getFullyQualifiedName().ifPresent(name -> byQualifiedName.put(name, type)));
    }

    /** Compara dos clases concretas. */
    public Comparison compare(ClassOrInterfaceDeclaration left, ClassOrInterfaceDeclaration right) {
        Context context = new Context(left, right);
        context.compareClasses();
        return context.result();
    }

    /** Compara dos mensajes de una misma clase, sin mirar sus nombres ({@code PER_FIELD_MESSAGES}). */
    public Comparison compareMessages(TypeDeclaration<?> owner, MethodDeclaration left, MethodDeclaration right) {
        Context context = new Context(owner, owner);
        owner.getFields().forEach(field -> field.getVariables().forEach(variable -> context.fieldMap
                .put(variable.getNameAsString(), variable.getNameAsString())));
        context.member = left.getNameAsString() + "/" + left.getParameters().size();
        context.sameProperties(left, right, List.of(), Set.of("name", "comment"));
        return context.result();
    }

    /** Los segmentos camelCase de un nombre ({@code loadAImmediate} → {@code load, A, Immediate}). */
    public static List<String> segments(String name) {
        return List.of(name.split("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])"));
    }

    /** El índice del único segmento en que difieren dos nombres, o -1. */
    public static int singleDifferingSegment(String left, String right) {
        List<String> a = segments(left);
        List<String> b = segments(right);
        if (a.size() != b.size()) {
            return -1;
        }
        int found = -1;
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).equals(b.get(i))) {
                if (found >= 0) {
                    return -1;
                }
                found = i;
            }
        }
        return found;
    }

    /** Los nombres de campos y constantes de un tipo (en minúsculas), para ver si un segmento nombra uno. */
    static Set<String> memberNames(TypeDeclaration<?> type) {
        Set<String> names = new java.util.LinkedHashSet<>();
        type.getFields().forEach(field -> field.getVariables().forEach(variable ->
                names.add(variable.getNameAsString().toLowerCase(Locale.ROOT))));
        if (type instanceof EnumDeclaration enumeration) {
            enumeration.getEntries().forEach(entry -> names.add(entry.getNameAsString().toLowerCase(Locale.ROOT)));
        }
        return names;
    }

    /**
     * D-170 (tramo 12g): los dos segmentos nombran constantes ({@code static final} o entradas de enum) de un mismo tipo
     * del dominio ({@code addBToA} / {@code addCToA} con {@code Register.B} y {@code Register.C}).
     */
    private boolean constantsOfOneDomainType(String a, String b) {
        return !a.equals(b) && byQualifiedName.values().stream().map(CloneNormalizer::constantNames)
                .anyMatch(names -> names.contains(a) && names.contains(b));
    }

    /** Los nombres de las constantes de un tipo (en minúsculas). */
    static Set<String> constantNames(TypeDeclaration<?> type) {
        Set<String> names = new java.util.LinkedHashSet<>();
        type.getFields().stream().filter(field -> field.isStatic() && field.isFinal())
                .forEach(field -> field.getVariables().forEach(variable ->
                        names.add(variable.getNameAsString().toLowerCase(Locale.ROOT))));
        if (type instanceof EnumDeclaration enumeration) {
            enumeration.getEntries().forEach(entry -> names.add(entry.getNameAsString().toLowerCase(Locale.ROOT)));
        }
        return names;
    }

    /** Navega un camino desde la raíz de un miembro (en una copia del mismo árbol). */
    public static Node at(Node root, List<Step> path) {
        Node current = root;
        for (Step step : path) {
            PropertyMetaModel property = current.getMetaModel().getAllPropertyMetaModels().get(step.property());
            Object value = property.getValue(current);
            current = step.index() < 0 ? (Node) value : ((NodeList<?>) value).get(step.index());
        }
        return current;
    }

    /** Compara caminos en el orden de un recorrido en preorden. */
    public static final Comparator<List<Step>> PREORDER = (a, b) -> {
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            int byProperty = Integer.compare(a.get(i).property(), b.get(i).property());
            if (byProperty != 0) {
                return byProperty;
            }
            int byIndex = Integer.compare(a.get(i).index(), b.get(i).index());
            if (byIndex != 0) {
                return byIndex;
            }
        }
        return Integer.compare(a.size(), b.size());
    };

    /** El estado de una comparación. */
    private final class Context {

        private final TypeDeclaration<?> leftType;
        private final TypeDeclaration<?> rightType;
        private final Map<String, String> fieldMap = new LinkedHashMap<>();
        private final Map<String, String> leftFields;
        private final Map<String, String> rightFields;
        private final List<Hole> holes = new ArrayList<>();
        private String member = "";
        private String difference;

        Context(TypeDeclaration<?> leftType, TypeDeclaration<?> rightType) {
            this.leftType = leftType;
            this.rightType = rightType;
            this.leftFields = fieldTypes(leftType);
            this.rightFields = fieldTypes(rightType);
        }

        Comparison result() {
            return new Comparison(difference == null ? holes : List.of(), difference);
        }

        private boolean differ(String what) {
            if (difference == null) {
                difference = (member.isEmpty() ? "" : member + ": ") + what;
            }
            return false;
        }

        void compareClasses() {
            ClassOrInterfaceDeclaration left = (ClassOrInterfaceDeclaration) leftType;
            ClassOrInterfaceDeclaration right = (ClassOrInterfaceDeclaration) rightType;
            if (left.isInterface() || right.isInterface() || !left.getTypeParameters().isEmpty()
                    || !right.getTypeParameters().isEmpty()) {
                differ("no son clases concretas sin parámetros de tipo");
                return;
            }
            if (!left.getModifiers().toString().equals(right.getModifiers().toString())
                    || !left.getExtendedTypes().toString().equals(right.getExtendedTypes().toString())
                    || !left.getImplementedTypes().toString().equals(right.getImplementedTypes().toString())) {
                differ("otros modificadores, otra superclase u otros roles");
                return;
            }
            if (hasOtherMembers(left) || hasOtherMembers(right)) {
                differ("tipos anidados o bloques de inicialización");
                return;
            }
            List<VariableDeclarator> leftVariables = variables(left);
            List<VariableDeclarator> rightVariables = variables(right);
            if (leftVariables.size() != rightVariables.size()) {
                differ("otro número de campos");
                return;
            }
            for (int i = 0; i < leftVariables.size(); i++) {
                VariableDeclarator a = leftVariables.get(i);
                VariableDeclarator b = rightVariables.get(i);
                FieldDeclaration fieldA = (FieldDeclaration) a.getParentNode().orElseThrow();
                FieldDeclaration fieldB = (FieldDeclaration) b.getParentNode().orElseThrow();
                if (!a.getTypeAsString().equals(b.getTypeAsString())
                        || !fieldA.getModifiers().toString().equals(fieldB.getModifiers().toString())) {
                    differ("el campo " + a.getNameAsString() + " no tiene el mismo tipo que " + b.getNameAsString());
                    return;
                }
                fieldMap.put(a.getNameAsString(), b.getNameAsString());
            }
            for (int i = 0; i < leftVariables.size(); i++) {
                VariableDeclarator a = leftVariables.get(i);
                VariableDeclarator b = rightVariables.get(i);
                member = a.getNameAsString();
                if (a.getInitializer().isPresent() != b.getInitializer().isPresent()) {
                    differ("un campo con valor inicial y el otro sin");
                    return;
                }
                if (a.getInitializer().isPresent() && !same(a.getInitializer().get(), b.getInitializer().get(),
                        List.of())) {
                    return;
                }
            }
            member = "";
            Map<String, BodyDeclaration<?>> leftMembers = callables(left);
            Map<String, BodyDeclaration<?>> rightMembers = callables(right);
            if (leftMembers == null || rightMembers == null || !leftMembers.keySet().equals(rightMembers.keySet())) {
                differ("otros mensajes o constructores (" + (leftMembers == null ? "?" : leftMembers.keySet()) + " / "
                        + (rightMembers == null ? "?" : rightMembers.keySet()) + ")");
                return;
            }
            for (Map.Entry<String, BodyDeclaration<?>> entry : leftMembers.entrySet()) {
                member = entry.getKey();
                if (!sameProperties(entry.getValue(), rightMembers.get(entry.getKey()), List.of(), Set.of("comment"))) {
                    return;
                }
            }
            member = "";
        }

        boolean same(Node left, Node right, List<Step> path) {
            if (difference != null) {
                return false;
            }
            if (left instanceof Expression a && right instanceof Expression b) {
                Optional<Boolean> decided = expressions(a, b, path);
                if (decided.isPresent()) {
                    return decided.get();
                }
            }
            if (left instanceof SimpleName a && right instanceof SimpleName b) {
                return a.asString().equals(b.asString()) || ownNames(a.asString(), b.asString())
                        || differ("'" + a + "' y '" + b + "'");
            }
            if (left.getClass() != right.getClass()) {
                return differ("'" + left + "' y '" + right + "' son de otra forma");
            }
            return sameProperties(left, right, path, Set.of("comment"));
        }

        boolean sameProperties(Node left, Node right, List<Step> path, Set<String> skipped) {
            List<PropertyMetaModel> properties = left.getMetaModel().getAllPropertyMetaModels();
            for (int i = 0; i < properties.size(); i++) {
                PropertyMetaModel property = properties.get(i);
                if (skipped.contains(property.getName())) {
                    continue;
                }
                Object a = property.getValue(left);
                Object b = property.getValue(right);
                if (property.isNodeList()) {
                    NodeList<?> listA = a == null ? new NodeList<>() : (NodeList<?>) a;
                    NodeList<?> listB = b == null ? new NodeList<>() : (NodeList<?>) b;
                    if (listA.size() != listB.size()) {
                        return differ("'" + left + "' y '" + right + "' tienen otra cantidad de " + property.getName());
                    }
                    for (int j = 0; j < listA.size(); j++) {
                        if (!same(listA.get(j), listB.get(j), extended(path, i, j))) {
                            return false;
                        }
                    }
                } else if (property.isNode()) {
                    if (a == null || b == null) {
                        if (a != b) {
                            return differ("'" + left + "' y '" + right + "'");
                        }
                        continue;
                    }
                    if (!same((Node) a, (Node) b, extended(path, i, -1))) {
                        return false;
                    }
                } else if (!Objects.equals(a, b)) {
                    return differ("'" + left + "' y '" + right + "'");
                }
            }
            return true;
        }

        private Optional<Boolean> expressions(Expression left, Expression right, List<Step> path) {
            if (left instanceof LiteralExpr && right instanceof LiteralExpr) {
                if (left.getClass() != right.getClass()) {
                    return Optional.of(differ("los literales '" + left + "' y '" + right + "' son de otro tipo"));
                }
                return Optional.of(left.toString().equals(right.toString()) || hole(HoleKind.LITERAL, left, right, path));
            }
            if (isConstant(left) && isConstant(right)) {
                FieldAccessExpr a = left.asFieldAccessExpr();
                FieldAccessExpr b = right.asFieldAccessExpr();
                if (!a.getScope().toString().equals(b.getScope().toString())) {
                    return Optional.of(differ("las constantes '" + left + "' y '" + right + "' son de otro tipo"));
                }
                return Optional.of(a.getNameAsString().equals(b.getNameAsString())
                        || hole(HoleKind.CONSTANT, left, right, path));
            }
            Optional<String> ownLeft = ownField(left, leftFields);
            Optional<String> ownRight = ownField(right, rightFields);
            if (ownLeft.isPresent() && ownRight.isPresent() && left.getClass() == right.getClass()) {
                if (ownRight.get().equals(fieldMap.get(ownLeft.get()))) {
                    return Optional.of(true);
                }
                return Optional.of(leftFields.get(ownLeft.get()).equals(rightFields.get(ownRight.get()))
                        ? hole(HoleKind.COLLABORATOR, left, right, path)
                        : differ("los campos '" + left + "' y '" + right + "' son de otro tipo"));
            }
            if (left instanceof FieldAccessExpr a && right instanceof FieldAccessExpr b && !a.getScope().isThisExpr()
                    && !a.getNameAsString().equals(b.getNameAsString())) {
                if (!same(a.getScope(), b.getScope(), extended(path, propertyIndex(a, "scope"), -1))) {
                    return Optional.of(false);
                }
                Optional<String> typeA = typeOf(a);
                return Optional.of(typeA.isPresent() && typeA.equals(typeOf(b))
                        ? hole(HoleKind.COLLABORATOR, left, right, path)
                        : differ("'" + left + "' y '" + right + "'"));
            }
            if (left instanceof MethodCallExpr a && right instanceof MethodCallExpr b
                    && !a.getNameAsString().equals(b.getNameAsString())) {
                if (!parallelSelector(a, b)) {
                    return Optional.of(differ("los mensajes '" + a.getNameAsString() + "' y '" + b.getNameAsString()
                            + "' no difieren en un solo segmento que nombre un campo o una constante del receptor"));
                }
                hole(HoleKind.PARALLEL_SELECTOR, left, right, path);
                return Optional.of(sameProperties(a, b, path, Set.of("comment", "name")));
            }
            return Optional.empty();
        }

        private boolean hole(HoleKind kind, Node left, Node right, List<Step> path) {
            holes.add(new Hole(member, List.copyOf(path), kind, left, right));
            return true;
        }

        private boolean ownNames(String left, String right) {
            return left.equals(leftType.getNameAsString()) && right.equals(rightType.getNameAsString());
        }

        private Optional<String> ownField(Expression expression, Map<String, String> fields) {
            if (expression instanceof NameExpr name && fields.containsKey(name.getNameAsString())) {
                return Optional.of(name.getNameAsString());
            }
            if (expression instanceof FieldAccessExpr access && access.getScope().isThisExpr()
                    && fields.containsKey(access.getNameAsString())) {
                return Optional.of(access.getNameAsString());
            }
            return Optional.empty();
        }

        private boolean parallelSelector(MethodCallExpr left, MethodCallExpr right) {
            if (left.getArguments().size() != right.getArguments().size()
                    || left.getScope().isPresent() != right.getScope().isPresent()) {
                return false;
            }
            int segment = singleDifferingSegment(left.getNameAsString(), right.getNameAsString());
            if (segment < 0) {
                return false;
            }
            String a = segments(left.getNameAsString()).get(segment).toLowerCase(Locale.ROOT);
            String b = segments(right.getNameAsString()).get(segment).toLowerCase(Locale.ROOT);
            if (constantsOfOneDomainType(a, b)) {
                return sameReceiver(left, right);
            }
            Optional<Expression> scope = left.getScope().filter(expression -> !expression.isThisExpr());
            if (scope.isEmpty()) {
                return memberNames(leftType).contains(a) && memberNames(rightType).contains(b);
            }
            Optional<String> type = typeOf(scope.get());
            if (type.isEmpty() || !type.equals(right.getScope().flatMap(this::typeOf))) {
                return false;
            }
            TypeDeclaration<?> receiver = byQualifiedName.get(type.get());
            return receiver != null && memberNames(receiver).contains(a) && memberNames(receiver).contains(b);
        }

        /** El mismo receptor: los dos sin receptor (o {@code this}), o dos receptores del mismo tipo. */
        private boolean sameReceiver(MethodCallExpr left, MethodCallExpr right) {
            Optional<Expression> scope = left.getScope().filter(expression -> !expression.isThisExpr());
            Optional<Expression> other = right.getScope().filter(expression -> !expression.isThisExpr());
            if (scope.isEmpty() || other.isEmpty()) {
                return scope.isEmpty() && other.isEmpty();
            }
            Optional<String> type = typeOf(scope.get());
            return type.isPresent() && type.equals(typeOf(other.get()));
        }

        private Optional<String> typeOf(Expression expression) {
            try {
                ResolvedType type = expression.calculateResolvedType();
                return Optional.of(type.isReferenceType() ? type.asReferenceType().getQualifiedName() : type.describe());
            } catch (RuntimeException | StackOverflowError e) {
                return Optional.empty();
            }
        }
    }

    private static boolean isConstant(Expression expression) {
        return expression instanceof FieldAccessExpr access && CONSTANT_NAME.matcher(access.getNameAsString()).matches()
                && !access.getScope().isThisExpr()
                && Character.isUpperCase(access.getScope().toString().charAt(0));
    }

    private static int propertyIndex(Node node, String name) {
        List<PropertyMetaModel> properties = node.getMetaModel().getAllPropertyMetaModels();
        for (int i = 0; i < properties.size(); i++) {
            if (properties.get(i).getName().equals(name)) {
                return i;
            }
        }
        throw new IllegalStateException(name);
    }

    private static List<Step> extended(List<Step> path, int property, int index) {
        List<Step> longer = new ArrayList<>(path);
        longer.add(new Step(property, index));
        return longer;
    }

    private static Map<String, String> fieldTypes(TypeDeclaration<?> type) {
        Map<String, String> fields = new LinkedHashMap<>();
        type.getFields().forEach(field -> field.getVariables().forEach(variable ->
                fields.put(variable.getNameAsString(), variable.getTypeAsString())));
        return fields;
    }

    private static List<VariableDeclarator> variables(ClassOrInterfaceDeclaration type) {
        List<VariableDeclarator> variables = new ArrayList<>();
        type.getFields().forEach(field -> variables.addAll(field.getVariables()));
        return variables;
    }

    private static boolean hasOtherMembers(ClassOrInterfaceDeclaration type) {
        return type.getMembers().stream().anyMatch(member -> !(member instanceof FieldDeclaration
                || member instanceof MethodDeclaration || member instanceof ConstructorDeclaration));
    }

    /** Los métodos y constructores por {@code selector/aridad} ({@code <init>/n}); nulo si hay sobrecargas repetidas. */
    private static Map<String, BodyDeclaration<?>> callables(ClassOrInterfaceDeclaration type) {
        Map<String, BodyDeclaration<?>> members = new LinkedHashMap<>();
        for (BodyDeclaration<?> member : type.getMembers()) {
            String key;
            if (member instanceof MethodDeclaration method) {
                key = method.getNameAsString() + "/" + method.getParameters().size();
            } else if (member instanceof ConstructorDeclaration constructor) {
                key = "<init>/" + constructor.getParameters().size();
            } else {
                continue;
            }
            if (members.put(key, member) != null) {
                return null;
            }
        }
        return members;
    }
}
