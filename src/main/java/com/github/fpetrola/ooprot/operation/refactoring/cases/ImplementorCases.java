package com.github.fpetrola.ooprot.operation.refactoring.cases;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BooleanLiteralExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;

/**
 * Los casos de un rol del dominio para {@code replaceConditionalWithPolymorphism} (Fase 9b, paso 11, D-117): cada
 * implementador es un caso. Da el oráculo de la especialización para un implementador: el discriminador (el parámetro o
 * el campo del dueño, o una variable de patrón ligada a él) es el objeto del caso; {@code d instanceof X} se pliega
 * cuando la relación entre el caso y {@code X} es segura (el rol, el propio caso, un supertipo directo, otro
 * implementador, o cualquier otro tipo del dominio si el caso solo implementa el rol y el rol no extiende nada); un
 * envío al discriminador se reemplaza por la respuesta del caso cuando todos los implementadores lo contestan con un
 * literal sin usar sus parámetros (bandera de tipo, E-107; etiqueta, E-111) y los argumentos no tienen efectos; y {@code "a".equals("b")} entre literales se pliega. Lo que no sabe lo deja: el residuo
 * decide si eso impide el refactoring.
 *
 * <p>Supone que el discriminador no es {@code null}: el dominio no escribe {@code null} (BODY_SUBSET), así que solo
 * puede llegar de afuera (D-117).
 */
public final class ImplementorCases {

    /** El nombre con que se reemplazan las variables de patrón ligadas al discriminador antes de especializar. */
    public static final String PATTERN_VARIABLE = "$caso";

    private final String role;
    private final Map<String, TypeDeclaration<?>> implementors;
    private final Set<String> domainClasses;
    private final Set<String> domainInterfaces;
    private final String discriminator;
    private final boolean discriminatorIsField;
    private final Set<String> roleSelectors;
    private final boolean roleIsFlat;

    /**
     * @param implementors        cada implementador del rol, por nombre simple
     * @param domainClasses       las clases (no interfaces) del dominio
     * @param domainInterfaces    las interfaces del dominio
     * @param roleSelectors       {@code selector/aridad} de los mensajes que declara el rol
     * @param roleIsFlat          si el rol no extiende otra interfaz: un implementador que solo implementa el rol no es
     *                            de ningún otro tipo del dominio
     */
    public ImplementorCases(String role, Map<String, TypeDeclaration<?>> implementors, Set<String> domainClasses,
            Set<String> domainInterfaces, String discriminator, boolean discriminatorIsField, Set<String> roleSelectors,
            boolean roleIsFlat) {
        this.role = role;
        this.implementors = Map.copyOf(implementors);
        this.domainClasses = Set.copyOf(domainClasses);
        this.domainInterfaces = Set.copyOf(domainInterfaces);
        this.discriminator = discriminator;
        this.discriminatorIsField = discriminatorIsField;
        this.roleSelectors = Set.copyOf(roleSelectors);
        this.roleIsFlat = roleIsFlat;
    }

    /** El oráculo para el caso dado; anota en {@code folded} cada prueba de tipo que pudo plegar. */
    public CaseOracle forCase(String implementor, Set<String> shadowed, Set<String> folded) {
        return expression -> answer(implementor, shadowed, folded, expression);
    }

    private Optional<Expression> answer(String implementor, Set<String> shadowed, Set<String> folded,
            Expression expression) {
        if (CaseMark.isMarked(expression)) {
            return Optional.empty();
        }
        return switch (expression) {
            case NameExpr name when name.getNameAsString().equals(PATTERN_VARIABLE) ->
                    Optional.of(CaseMark.mark(new NameExpr(implementor), implementor));
            case NameExpr name when name.getNameAsString().equals(discriminator) && !shadowed.contains(discriminator) ->
                    Optional.of(discriminatorMark(implementor));
            case FieldAccessExpr access when discriminatorIsField && access.getScope() instanceof ThisExpr
                    && access.getNameAsString().equals(discriminator) -> Optional.of(discriminatorMark(implementor));
            case InstanceOfExpr test when CaseMark.isMarked(test.getExpression()) && test.getPattern().isEmpty() ->
                    instanceOf(implementor, test.getType()).map(value -> {
                        folded.add("instanceof");
                        return new BooleanLiteralExpr(value);
                    });
            case MethodCallExpr call -> call(implementor, call, folded);
            default -> Optional.empty();
        };
    }

    private Expression discriminatorMark(String implementor) {
        NameExpr mark = CaseMark.mark(new NameExpr(implementor), implementor);
        mark.setData(DISCRIMINATOR, Boolean.TRUE);
        return mark;
    }

    /** Si la marca es la del discriminador (de tipo estático el rol) y no la de una variable de patrón. */
    public static boolean isDiscriminator(Expression mark) {
        return mark.containsData(DISCRIMINATOR);
    }

    private static final com.github.javaparser.ast.DataKey<Boolean> DISCRIMINATOR = new com.github.javaparser.ast.DataKey<>() {
    };

    /** {@code caso instanceof X}: vacío si la relación no es segura. */
    private Optional<Boolean> instanceOf(String implementor, com.github.javaparser.ast.type.Type tested) {
        if (!(tested instanceof ClassOrInterfaceType type) || type.getTypeArguments().isPresent()) {
            return Optional.empty();
        }
        String name = type.getNameWithScope();
        if (name.equals(role) || name.equals("Object") || name.equals("java.lang.Object")) {
            return Optional.of(true);
        }
        if (name.equals(implementor)) {
            return Optional.of(true);
        }
        Set<String> supertypes = implementedBy(implementor);
        if (supertypes.contains(name)) {
            return Optional.of(true);
        }
        boolean flat = supertypes.equals(Set.of(role)) && roleIsFlat;
        if (implementors.containsKey(name) || flat && (domainClasses.contains(name) || domainInterfaces.contains(name))) {
            return Optional.of(false);
        }
        return Optional.empty();
    }

    private Set<String> implementedBy(String implementor) {
        Set<String> names = new HashSet<>();
        TypeDeclaration<?> type = implementors.get(implementor);
        if (type instanceof com.github.javaparser.ast.nodeTypes.NodeWithImplements<?> implementing) {
            implementing.getImplementedTypes().forEach(found -> names.add(found.getNameAsString()));
        }
        if (type instanceof com.github.javaparser.ast.body.ClassOrInterfaceDeclaration declaration) {
            declaration.getExtendedTypes().forEach(found -> names.add(found.getNameAsString()));
        }
        return names;
    }

    private Optional<Expression> call(String implementor, MethodCallExpr call, Set<String> folded) {
        Optional<Expression> scope = call.getScope();
        if (call.getNameAsString().equals("equals") && call.getArguments().size() == 1 && scope.isPresent()
                && scope.get() instanceof StringLiteralExpr one && call.getArgument(0) instanceof StringLiteralExpr other) {
            return Optional.of(new BooleanLiteralExpr(one.getValue().equals(other.getValue())));
        }
        if (scope.isEmpty() || !CaseMark.isMarked(scope.get())
                || !roleSelectors.contains(call.getNameAsString() + "/" + call.getArguments().size())
                || !isFlag(call.getNameAsString(), call.getArguments().size())
                || !call.getArguments().stream().allMatch(ImplementorCases::withoutEffects)) {
            return Optional.empty();
        }
        return constantAnswer(implementors.get(implementor), call.getNameAsString(), call.getArguments().size())
                .map(answer -> {
                    folded.add(call.getNameAsString());
                    return answer;
                });
    }

    /**
     * Una bandera o etiqueta de tipo: todos los implementadores contestan el mensaje con un literal. Un mensaje que solo
     * algunos contestan con un literal es comportamiento, no una pregunta por el tipo, y no se pliega (D-117).
     */
    private boolean isFlag(String selector, int arity) {
        return implementors.values().stream().allMatch(type -> constantAnswer(type, selector, arity).isPresent());
    }

    /**
     * La respuesta del implementador al mensaje si es un literal (no {@code null}) que no depende de sus parámetros:
     * el cuerpo es exactamente {@code return literal;}, plegado entre literales. Otras formas (una constante disfrazada,
     * E-112) no se pliegan: el condicional queda como prueba que no se pudo plegar.
     */
    private static Optional<Expression> constantAnswer(TypeDeclaration<?> implementor, String selector, int arity) {
        List<MethodDeclaration> methods = implementor.getMethodsByName(selector).stream()
                .filter(method -> method.getParameters().size() == arity && !method.isStatic()).toList();
        if (methods.size() != 1 || methods.getFirst().getBody().isEmpty()) {
            return Optional.empty();
        }
        BlockStmt body = methods.getFirst().getBody().get();
        if (body.getStatements().size() != 1 || !(body.getStatement(0) instanceof ReturnStmt returned)
                || returned.getExpression().isEmpty()) {
            return Optional.empty();
        }
        Expression value = new CaseSpecializer(expression -> Optional.empty()).specialize(returned.getExpression().get());
        boolean literal = value instanceof BooleanLiteralExpr || value instanceof IntegerLiteralExpr
                || value instanceof CharLiteralExpr || value instanceof StringLiteralExpr;
        return literal ? Optional.of(value.clone()) : Optional.empty();
    }

    /** Un argumento que se puede dejar de evaluar: un literal, un nombre, un campo propio o el caso. */
    private static boolean withoutEffects(Expression argument) {
        return argument instanceof LiteralExpr || argument instanceof NameExpr || CaseMark.isMarked(argument)
                || argument instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr;
    }
}
