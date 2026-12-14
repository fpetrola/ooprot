package com.github.fpetrola.ooprot.operation.modeling;

import java.util.Map;
import java.util.Optional;

import com.github.fpetrola.ooprot.model.VariableName;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.operation.ParameterSpec;
import com.github.fpetrola.ooprot.parser.ParsedExpression;
import com.github.fpetrola.ooprot.parser.ParsedType;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

/**
 * Un campo privado que pidió el agente: un campo de un value object, o un colaborador de un
 * concepto. Un colaborador {@code internal} es estado propio: no entra por el constructor; si es una
 * colección se inicializa vacía ({@code Map} → {@code new HashMap<>()}); si es otro tipo necesita
 * {@code initial}: una constante ({@code Tipo.CONSTANTE}) o una creación con literales
 * ({@code new Tipo(0)}).
 *
 * <p>Todos son {@code final} salvo el estado interno con {@code initial} (E-093, D-091): es el estado propio que
 * los mensajes del concepto reemplazan por un valor nuevo ({@code estado = estado.siguiente()}). Las colecciones
 * internas cambian por sus mensajes y siguen {@code final}; los colaboradores de constructor y los campos de un
 * value object, también.
 */
final class FieldBlueprint {

    /** Los campos de un campo de value object. */
    static final ParameterSpec FIELD = ParameterSpec.none()
            .withRequiredText("name", "Nombre del campo (minúscula inicial).")
            .withRequiredText("type", "Tipo del campo.");

    /** Los campos de un colaborador de concepto. */
    static final ParameterSpec COLLABORATOR = ParameterSpec.none()
            .withRequiredText("name", "Nombre del campo (minúscula inicial).")
            .withRequiredText("type", "Tipo del dominio, java.time.* o colección de ellos.")
            .withOptionalFlag("internal", "Estado propio: no es parámetro del constructor.")
            .withOptionalText("initial", "Solo con internal sobre un tipo del dominio: Tipo.CONSTANTE o new Tipo(literales); en una"
                    + " colección, List.of(...) o Set.of(...) de esos valores.");

    private static final Map<String, String> EMPTY_COLLECTIONS = Map.ofEntries(Map.entry("Map", "HashMap"),
            Map.entry("HashMap", "HashMap"), Map.entry("LinkedHashMap", "LinkedHashMap"), Map.entry("SortedMap", "TreeMap"),
            Map.entry("NavigableMap", "TreeMap"), Map.entry("TreeMap", "TreeMap"), Map.entry("EnumMap", ""),
            Map.entry("List", "ArrayList"), Map.entry("ArrayList", "ArrayList"), Map.entry("LinkedList", "LinkedList"),
            Map.entry("Collection", "ArrayList"), Map.entry("Set", "HashSet"), Map.entry("HashSet", "HashSet"),
            Map.entry("LinkedHashSet", "LinkedHashSet"), Map.entry("SortedSet", "TreeSet"), Map.entry("NavigableSet", "TreeSet"),
            Map.entry("TreeSet", "TreeSet"), Map.entry("Queue", "ArrayDeque"), Map.entry("Deque", "ArrayDeque"),
            Map.entry("ArrayDeque", "ArrayDeque"));

    private final VariableName name;
    private final ParsedType type;
    private final boolean internal;
    private final Optional<Expression> initializer;
    private final boolean reassignable;

    private FieldBlueprint(VariableName name, ParsedType type, boolean internal, Optional<Expression> initializer,
            boolean reassignable) {
        this.name = name;
        this.type = type;
        this.internal = internal;
        this.initializer = initializer;
        this.reassignable = reassignable;
    }

    /** Un campo de value object: entra por el constructor. */
    static FieldBlueprint field(OperationRequest request, SnippetParser parser) {
        return new FieldBlueprint(parser.variableName(request.pathOf("name"), request.requiredText("name")),
                parser.type(request.pathOf("type"), request.requiredText("type")), false, Optional.empty(), false);
    }

    /** Un colaborador de concepto, dado como objeto {@code {name, type, internal?, initial?}}. */
    static FieldBlueprint collaborator(OperationRequest request, SnippetParser parser) {
        return collaborator(request, parser, "name", "type");
    }

    /** Un colaborador con los nombres de argumento de {@code addCollaborator}. */
    static FieldBlueprint collaborator(OperationRequest request, SnippetParser parser, String nameArgument,
            String typeArgument) {
        VariableName name = parser.variableName(request.pathOf(nameArgument), request.requiredText(nameArgument));
        ParsedType type = parser.type(request.pathOf(typeArgument), request.requiredText(typeArgument));
        boolean internal = request.flag("internal");
        Optional<ParsedExpression> initial = request.text("initial")
                .map(text -> parser.nonNullExpression(request.pathOf("initial"), text));
        if (initial.isPresent() && !internal) {
            throw new InvalidArgument(request.pathOf("initial"), initial.get().toString(),
                    "initial solo junto con internal: true").exception();
        }
        if (!internal) {
            return new FieldBlueprint(name, type, false, Optional.empty(), false);
        }
        String raw = type.typeName().toString().replaceAll("<.*", "");
        Optional<Expression> initializer = initial.map(expression -> isBasicType(raw) && expression.copy().isLiteralExpr()
                        ? expression.copy() : EMPTY_COLLECTIONS.containsKey(raw)
                                ? collectionOfInitials(request, expression) : constantOrLiteralCreation(request, expression))
                .or(() -> Optional.ofNullable(EMPTY_COLLECTIONS.get(raw)).filter(concrete -> !concrete.isEmpty())
                        .map(concrete -> new GeneratedCode("new " + concrete + "<>()").expression()));
        if (initializer.isEmpty()) {
            throw new InvalidArgument(request.pathOf("initial"), "",
                    "un valor inicial (Tipo.CONSTANTE o new Tipo(literales)) para el estado interno de tipo " + type.typeName())
                    .exception();
        }
        return new FieldBlueprint(name, type, true, initializer, initial.isPresent() && !EMPTY_COLLECTIONS.containsKey(raw));
    }

    /** Primitivos, sus envoltorios y String (lo que PRIMITIVE_COLLABORATOR rechaza en un concepto, P-13). */
    private static final java.util.Set<String> BASIC_TYPES = java.util.Set.of("boolean", "byte", "short", "int", "long",
            "char", "float", "double", "Boolean", "Byte", "Short", "Integer", "Long", "Character", "Float", "Double",
            "String", "java.lang.String");

    /**
     * Un estado interno de un tipo básico con un literal ({@code boolean activo = false}) se genera igual, para que lo
     * juzgue {@code PRIMITIVE_COLLABORATOR}, que explica el rechazo y sugiere un value object (revisión de la Fase 6,
     * P-13: hoy los datos sueltos en un concepto se rechazan; pregunta abierta para el usuario).
     */
    private static boolean isBasicType(String raw) {
        return BASIC_TYPES.contains(raw);
    }

    /**
     * Una colección interna con valores iniciales (D-161, tramo 12d): {@code List.of(...)} o {@code Set.of(...)} cuyos
     * elementos son cada uno {@code Tipo.CONSTANTE} o {@code new Tipo(literales)}: el conjunto de patrones de un
     * decodificador ({@code List.of(new HaltPattern(), new NopPattern())}). Sigue {@code final}.
     */
    private static Expression collectionOfInitials(OperationRequest request, ParsedExpression initial) {
        Expression expression = initial.copy();
        boolean listOf = expression instanceof com.github.javaparser.ast.expr.MethodCallExpr call
                && call.getNameAsString().equals("of") && call.getScope()
                        .filter(scope -> java.util.Set.of("List", "Set").contains(scope.toString())).isPresent()
                && call.getArguments().stream().allMatch(FieldBlueprint::isConstantOrLiteralCreation);
        if (!listOf) {
            throw new InvalidArgument(request.pathOf("initial"), initial.toString(),
                    "List.of(...) o Set.of(...) con Tipo.CONSTANTE o new Tipo(literales)").exception();
        }
        return expression;
    }

    private static boolean isConstantOrLiteralCreation(Expression expression) {
        boolean constant = expression.isFieldAccessExpr() && expression.asFieldAccessExpr().getScope().isNameExpr();
        boolean literalCreation = expression instanceof ObjectCreationExpr creation
                && creation.getAnonymousClassBody().isEmpty() && creation.getScope().isEmpty()
                && creation.getArguments().stream().allMatch(Expression::isLiteralExpr);
        return constant || literalCreation;
    }

    private static Expression constantOrLiteralCreation(OperationRequest request, ParsedExpression initial) {
        Expression expression = initial.copy();
        boolean constant = expression.isFieldAccessExpr() && expression.asFieldAccessExpr().getScope().isNameExpr();
        boolean literalCreation = expression instanceof ObjectCreationExpr creation
                && creation.getAnonymousClassBody().isEmpty() && creation.getScope().isEmpty()
                && creation.getArguments().stream().allMatch(Expression::isLiteralExpr);
        if (!constant && !literalCreation) {
            throw new InvalidArgument(request.pathOf("initial"), initial.toString(),
                    "Tipo.CONSTANTE o new Tipo(literales)").exception();
        }
        return expression;
    }

    VariableName name() {
        return name;
    }

    boolean entersThroughConstructor() {
        return !internal;
    }

    void addTo(TypeDeclaration<?> type) {
        VariableDeclarator variable = new VariableDeclarator();
        variable.setName(name.toString());
        this.type.installAsTypeOf(variable);
        initializer.ifPresent(value -> variable.setInitializer(value.clone()));
        com.github.javaparser.ast.NodeList<Modifier> modifiers = new com.github.javaparser.ast.NodeList<>(Modifier.privateModifier());
        if (!reassignable) {
            modifiers.add(Modifier.finalModifier());
        }
        type.addMember(new FieldDeclaration(modifiers, variable));
    }

    Parameter asParameter() {
        Parameter parameter = new Parameter();
        parameter.setName(name.toString());
        type.installAsTypeOf(parameter);
        return parameter;
    }

    String typeName() {
        return type.typeName().toString();
    }
}
