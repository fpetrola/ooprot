package com.github.fpetrola.ooprot.rules.body;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.metrics.StaticType;
import com.github.fpetrola.ooprot.rules.CodeBody;
import com.github.fpetrola.ooprot.rules.structure.ConstantAnswer;
import com.github.fpetrola.ooprot.rules.structure.TypeCodeShape;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.TextBlockLiteralExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.resolution.declarations.ResolvedMethodDeclaration;
import com.github.javaparser.resolution.declarations.ResolvedValueDeclaration;
import com.github.javaparser.resolution.types.ResolvedType;

/**
 * Para {@code TYPE_DISPATCH} (tramo 8a): qué expresión hace de discriminador y contra qué clase de constante se compara.
 * Las constantes que reconoce son un literal de texto, de carácter o entero, una constante de un enum y una constante
 * {@code static final} con nombre en mayúsculas: de texto, de carácter, entera, o del propio tipo en un value object del
 * dominio ({@code Categoria.TARJETA}). Una constante del JDK que no es de texto ni entera ({@code BigDecimal.ZERO}) no
 * cuenta. Si el solver no resuelve una constante con nombre, no decide sobre ella, salvo en la etiqueta de un
 * {@code case}, donde un nombre suelto solo puede ser una constante de enum.
 *
 * <p>Desde la revisión del tramo 8a: una local que no se reasigna se pliega a su valor (E-153) y la constante armada,
 * con {@link ConstantAnswer} ({@code "tar" + "jeta"}, E-154); el discriminador se lleva a su raíz atravesando las
 * transformaciones del JDK sin argumentos que no cambian su tipo ({@code tipo.trim()} es {@code tipo}, E-155); un enum
 * ajeno al dominio ({@code DayOfWeek}) es {@link Kind#FOREIGN_ENUM} y un value object que se construye fuera de sus
 * constantes, {@link Kind#OPEN_CONSTANT} (D-142).
 */
final class Discriminator {

    /** La clase de constante contra la que se compara el discriminador. */
    enum Kind {
        TEXT, CHARACTER, ENUM, VALUE_CONSTANT, INTEGRAL,
        /** Una constante de un enum ajeno al dominio ({@code DayOfWeek.SATURDAY}): sin salida en el protocolo (D-142). */
        FOREIGN_ENUM,
        /** Una constante de un value object del dominio que no es un tipo cerrado ({@code Saldo.CERO}): no es un caso. */
        OPEN_CONSTANT;

        /**
         * Si una cadena sobre esta clase de constante es determinista. No lo es con un entero ni con un carácter contra
         * literales (los casos base, los plurales y el parsing tienen la misma forma: D-138, D-142), ni con un enum ajeno.
         */
        boolean decides() {
            return this == TEXT || this == ENUM || this == VALUE_CONSTANT;
        }

        /** Si el refactoring puede comparar dos constantes de esta clase sin evaluar una igualdad propia. */
        boolean isLiteral() {
            return this == TEXT || this == CHARACTER || this == INTEGRAL;
        }

        /** Si la constante cuenta como un caso de una cadena. */
        boolean isCase() {
            return this != OPEN_CONSTANT;
        }
    }

    /** Una constante reconocida: su clase y su texto canónico (el valor plegado si era una local o una concatenación). */
    record Constant(Kind kind, String text) {
    }

    private static final Set<String> TEXT_TYPES = Set.of("java.lang.String", "java.lang.CharSequence");
    private static final Set<String> INTEGRAL_TYPES = Set.of("int", "long", "short", "byte", "java.lang.Integer",
            "java.lang.Long", "java.lang.Short", "java.lang.Byte");
    private static final Set<UnaryExpr.Operator> INCREMENTS = Set.of(UnaryExpr.Operator.PREFIX_INCREMENT,
            UnaryExpr.Operator.PREFIX_DECREMENT, UnaryExpr.Operator.POSTFIX_INCREMENT,
            UnaryExpr.Operator.POSTFIX_DECREMENT);
    private static final String CONSTANT_NAME = "[A-Z][A-Z0-9_]*";
    private static final int MAX_FOLDS = 3;

    private Discriminator() {
    }

    /** La constante de la expresión, o vacío si no es una constante que reconozca. */
    static Optional<Constant> constant(Expression expression, boolean caseLabel, Optional<Expression> selector) {
        return constant(expression, caseLabel, selector, 0);
    }

    private static Optional<Constant> constant(Expression expression, boolean caseLabel, Optional<Expression> selector,
            int folds) {
        Expression value = unwrapped(expression);
        if (value instanceof UnaryExpr unary && unary.getOperator() == UnaryExpr.Operator.MINUS) {
            value = unwrapped(unary.getExpression());
        }
        if (value instanceof StringLiteralExpr || value instanceof TextBlockLiteralExpr) {
            return Optional.of(new Constant(Kind.TEXT, unwrapped(expression).toString()));
        }
        if (value instanceof CharLiteralExpr) {
            return Optional.of(new Constant(Kind.CHARACTER, unwrapped(expression).toString()));
        }
        if (value instanceof IntegerLiteralExpr || value instanceof LongLiteralExpr) {
            return Optional.of(new Constant(Kind.INTEGRAL, unwrapped(expression).toString()));
        }
        if (value instanceof BinaryExpr) {
            return folded(value);
        }
        if (value instanceof NameExpr name && folds < MAX_FOLDS) {
            Optional<Expression> local = onlyValueOfLocal(name);
            if (local.isPresent()) {
                return constant(local.get(), false, Optional.empty(), folds + 1);
            }
        }
        String name = value instanceof NameExpr simple ? simple.getNameAsString()
                : value instanceof FieldAccessExpr access ? access.getNameAsString() : "";
        if (!name.matches(CONSTANT_NAME)) {
            return Optional.empty();
        }
        Optional<Kind> resolved = resolvedKind(value);
        if (resolved.isEmpty() && caseLabel && value instanceof NameExpr) {
            resolved = Optional.of(selector.map(Discriminator::enumKindOf).orElse(Kind.ENUM));
        }
        String text = value.toString();
        return resolved.map(kind -> new Constant(kind, text));
    }

    /** Una concatenación o una operación entre literales, plegada por {@link ConstantAnswer} (E-154). */
    private static Optional<Constant> folded(Expression expression) {
        Optional<MethodDeclaration> method = expression.findAncestor(MethodDeclaration.class);
        Optional<TypeDeclaration<?>> owner = expression.findAncestor(TypeDeclaration.class)
                .map(found -> (TypeDeclaration<?>) found);
        if (method.isEmpty() || owner.isEmpty()) {
            return Optional.empty();
        }
        Optional<String> value = new ConstantAnswer(owner.get()).constantOf(expression, method.get());
        if (value.isEmpty()) {
            return Optional.empty();
        }
        String text = value.get();
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            return Optional.of(new Constant(Kind.TEXT, text));
        }
        if (text.matches("'.+'")) {
            return Optional.of(new Constant(Kind.CHARACTER, text));
        }
        return text.matches("-?[0-9]+L?") ? Optional.of(new Constant(Kind.INTEGRAL, text)) : Optional.empty();
    }

    /** El único valor de una local del miembro que no se reasigna (E-153), o vacío si no es una local así. */
    private static Optional<Expression> onlyValueOfLocal(NameExpr name) {
        Optional<CallableDeclaration<?>> callable = callableOf(name);
        if (callable.isEmpty()) {
            return Optional.empty();
        }
        String local = name.getNameAsString();
        List<VariableDeclarator> declared = callable.get().findAll(VariableDeclarator.class,
                candidate -> candidate.getNameAsString().equals(local)
                        && candidate.getParentNode().filter(VariableDeclarationExpr.class::isInstance).isPresent());
        boolean reassigned = callable.get().findAll(AssignExpr.class).stream().map(AssignExpr::getTarget)
                .anyMatch(target -> target instanceof NameExpr assigned && assigned.getNameAsString().equals(local))
                || callable.get().findAll(UnaryExpr.class, unary -> INCREMENTS.contains(unary.getOperator()) && unary.getExpression() instanceof NameExpr changed
                        && changed.getNameAsString().equals(local)).stream().findAny().isPresent();
        if (declared.size() != 1 || reassigned) {
            return Optional.empty();
        }
        return declared.getFirst().getInitializer();
    }

    private static Optional<Kind> resolvedKind(Expression constant) {
        try {
            ResolvedValueDeclaration declaration = constant instanceof NameExpr name ? name.resolve()
                    : ((FieldAccessExpr) constant).resolve();
            if (declaration.isEnumConstant()) {
                return Optional.of(isDomain(declaration.getType()) ? Kind.ENUM : Kind.FOREIGN_ENUM);
            }
            if (!declaration.isField() || !declaration.asField().isStatic()) {
                return Optional.empty();
            }
            ResolvedType type = declaration.getType();
            String described = type.describe();
            if (TEXT_TYPES.contains(described)) {
                return Optional.of(Kind.TEXT);
            }
            if (described.equals("char") || described.equals("java.lang.Character")) {
                return Optional.of(Kind.CHARACTER);
            }
            if (INTEGRAL_TYPES.contains(described)) {
                return Optional.of(Kind.INTEGRAL);
            }
            String owner = declaration.asField().declaringType().getQualifiedName();
            boolean ownType = type.isReferenceType() && type.asReferenceType().getQualifiedName().equals(owner);
            Optional<Node> domain = declaration.asField().declaringType().toAst();
            if (!ownType || domain.isEmpty()) {
                return Optional.empty();
            }
            if (declaration.asField().declaringType().isEnum()) {
                return Optional.of(Kind.ENUM);
            }
            return Optional.of(domain.get() instanceof TypeDeclaration<?> declared && TypeCodeShape.of(declared)
                    .isPresent() ? Kind.VALUE_CONSTANT : Kind.OPEN_CONSTANT);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** La clase de enum de las etiquetas de un {@code switch} según el tipo del selector; del dominio si no resuelve. */
    private static Kind enumKindOf(Expression selector) {
        try {
            ResolvedType type = new StaticType(selector).resolve();
            return type.isReferenceType() && !isDomain(type) ? Kind.FOREIGN_ENUM : Kind.ENUM;
        } catch (RuntimeException e) {
            return Kind.ENUM;
        }
    }

    private static boolean isDomain(ResolvedType type) {
        return type.isReferenceType() && type.asReferenceType().getTypeDeclaration()
                .flatMap(declaration -> declaration.toAst()).isPresent();
    }

    /**
     * La clave del discriminador: un campo propio (con o sin {@code this}) es el mismo en todo el tipo que lo declara, así
     * que sus comparaciones se juntan aunque estén repartidas en privados; cualquier otra expresión (un parámetro, una
     * local, un mensaje) es la misma solo dentro de su miembro. Se toma la raíz del discriminador ({@link #root}).
     */
    static String key(Expression subject, CodeBody body) {
        Expression value = root(subject);
        TypeDeclaration<?> owner = body.owner();
        String field = value instanceof NameExpr name && !declaredLocally(name) ? name.getNameAsString()
                : value instanceof FieldAccessExpr access && access.getScope().isThisExpr() ? access.getNameAsString()
                        : null;
        if (field != null && owner.getFieldByName(field).filter(declared -> !declared.isStatic()).isPresent()) {
            return "field:" + owner.getNameAsString() + "." + field;
        }
        return "member:" + body.member() + ":" + value;
    }

    /**
     * La raíz del discriminador (E-155): sin paréntesis ni casts, y sin las transformaciones del JDK sin argumentos que
     * devuelven el mismo tipo que reciben ({@code trim()}, {@code strip()}, {@code toLowerCase()}): la misma pregunta
     * escrita de otra forma. Un mensaje del dominio o uno que cambia el tipo ({@code length()}) corta.
     */
    static Expression root(Expression subject) {
        Expression value = unwrapped(subject);
        while (value instanceof MethodCallExpr call && call.getArguments().isEmpty() && call.getScope().isPresent()
                && isSameTypeJdkTransformation(call)) {
            value = unwrapped(call.getScope().get());
        }
        return value;
    }

    private static boolean isSameTypeJdkTransformation(MethodCallExpr call) {
        try {
            ResolvedMethodDeclaration method = call.resolve();
            if (method.declaringType().toAst().isPresent()) {
                return false;
            }
            ResolvedType receiver = new StaticType(call.getScope().get()).resolve();
            return receiver.isReferenceType() && method.getReturnType().isReferenceType()
                    && method.getReturnType().describe().equals(receiver.describe());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Si el código es una fábrica estática que construye el propio tipo (D-143, provisoria: el parsing de borde). */
    static boolean isOwnFactory(CodeBody body) {
        return body.nodes().getFirst().getParentNode().filter(MethodDeclaration.class::isInstance)
                .map(MethodDeclaration.class::cast).filter(method -> method.isStatic() && method.getType().asString()
                        .equals(body.owner().getNameAsString())).isPresent();
    }

    /** Si el enum del dominio tiene datos (argumentos, campos, constructores o cuerpos por constante): no es la forma B. */
    static boolean hasData(EnumDeclaration enumeration) {
        return !enumeration.getFields().stream().allMatch(field -> field.isStatic())
                || !enumeration.getConstructors().isEmpty()
                || enumeration.getEntries().stream().anyMatch(entry -> !entry.getArguments().isEmpty()
                        || !entry.getClassBody().isEmpty())
                || !enumeration.getImplementedTypes().isEmpty();
    }

    private static boolean declaredLocally(NameExpr name) {
        Optional<CallableDeclaration<?>> callable = callableOf(name);
        Node scope = callable.isPresent() ? callable.get() : name.findRootNode();
        boolean parameter = callable.isPresent() && callable.get().getParameters().stream()
                .map(Parameter::getNameAsString).anyMatch(found -> found.equals(name.getNameAsString()));
        return parameter || scope.findFirst(VariableDeclarator.class, local -> local.getNameAsString()
                .equals(name.getNameAsString()) && local.getParentNode()
                        .filter(VariableDeclarationExpr.class::isInstance).isPresent())
                .isPresent();
    }

    @SuppressWarnings("unchecked")
    private static Optional<CallableDeclaration<?>> callableOf(Node node) {
        return node.findAncestor(CallableDeclaration.class).map(found -> (CallableDeclaration<?>) found);
    }

    static Expression unwrapped(Expression expression) {
        Expression value = expression;
        while (value instanceof EnclosedExpr || value instanceof CastExpr) {
            value = value instanceof EnclosedExpr enclosed ? enclosed.getInner() : ((CastExpr) value).getExpression();
        }
        return value;
    }
}
