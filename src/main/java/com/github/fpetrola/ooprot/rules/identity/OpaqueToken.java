package com.github.fpetrola.ooprot.rules.identity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.structure.TrivialOperation;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;

/**
 * La ficha opaca de plan §8.6, familia A: un value object cuyo estado solo sirve para decir "soy el mismo".
 * <ul>
 * <li>A1: todos sus campos de instancia son de un tipo de identidad ({@code String}, {@code CharSequence}, un entero,
 *     {@code Long}, {@code BigInteger}, {@code UUID}) o de otro tipo que ya es ficha opaca (envolturas anidadas);</li>
 * <li>A2 y A3: ninguna operación de instancia es real. Son de ficha las triviales de {@code EMPTY_VALUE_OBJECT}
 *     ({@link TrivialOperation}: accesor, igualdad, comparación con otro o con un parámetro, conversión, dato derivado),
 *     la validación de formato de un texto ({@code esValido() { return valor.matches("..."); }}, A4) y la sucesión
 *     ({@code siguiente() { return new CarritoId(numero + 1); }}, que además es acuñación, C4);</li>
 * <li>no enumera valores: un value object con constantes de su tipo ({@code INICIAL}, {@code FINAL}) es un conjunto de
 *     valores con nombre (lo mira {@code TYPE_CODE}), no un identificador.</li>
 * </ul>
 * Un umbral numérico ({@code cantidad == 3}), un cálculo o una operación que usa un parámetro para algo que no es
 * compararlo por igualdad son reales: {@code Dinero}, {@code Isbn} con dígito verificador, {@code Email.esDelDominio}.
 * Solo la forma no decide nada (un {@code Email} también podría serlo): suma al puntaje de {@code DISGUISED_IDENTITY}.
 */
final class OpaqueToken {

    private static final Set<String> IDENTITY_TYPES = Set.of("String", "CharSequence", "int", "long", "short", "byte",
            "char", "Integer", "Long", "Short", "Byte", "Character", "BigInteger", "UUID");
    private static final Set<String> TEXT_TYPES = Set.of("String", "CharSequence");
    private static final Set<String> FORMAT_CALLS = Set.of("matches", "startsWith", "endsWith", "contains", "isBlank",
            "isEmpty", "length", "charAt", "equalsIgnoreCase", "equals");
    private static final Set<BinaryExpr.Operator> FORMAT_OPERATORS = Set.of(BinaryExpr.Operator.EQUALS,
            BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
            BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS, BinaryExpr.Operator.AND,
            BinaryExpr.Operator.OR);

    private final TypeDeclaration<?> type;
    private final Predicate<String> opaqueDomainType;

    /**
     * @param opaqueDomainType si un tipo del dominio (nombre simple) ya es ficha opaca, para las envolturas anidadas
     */
    OpaqueToken(TypeDeclaration<?> type, Predicate<String> opaqueDomainType) {
        this.type = type;
        this.opaqueDomainType = opaqueDomainType;
    }

    /** Si es una ficha opaca (A1 a A4). */
    boolean isOpaque() {
        if (!isValueObject() || hasOwnConstants()) {
            return false;
        }
        Map<String, Type> fields = fields();
        return !fields.isEmpty() && fields.values().stream().allMatch(this::isIdentityType)
                && operations().values().stream().allMatch(kind -> !kind.equals(REAL));
    }

    /**
     * A1 solo: todos sus campos son de un tipo de identidad (o de otra ficha), tenga o no operaciones reales. Un
     * {@code ClienteId(long numero)} con {@code esValido() { return numero > 0; }} no es ficha (el umbral es real), pero
     * no tiene más estado que el id (D-129).
     */
    boolean holdsOnlyIdentity() {
        Map<String, Type> fields = fields();
        return isValueObject() && !fields.isEmpty() && fields.values().stream().allMatch(this::isIdentityType);
    }

    /** Si una de sus operaciones acuña el valor siguiente ({@code new CarritoId(numero + 1)}, C4). */
    boolean mints() {
        return operations().containsValue(SUCCESSION);
    }

    /** Sus campos de instancia (y componentes, si es un record), con su tipo escrito. */
    Map<String, Type> fields() {
        Map<String, Type> fields = new LinkedHashMap<>();
        if (type instanceof RecordDeclaration record) {
            record.getParameters().forEach(parameter -> fields.put(parameter.getNameAsString(), parameter.getType()));
        }
        for (FieldDeclaration field : type.getFields()) {
            if (!field.isStatic()) {
                field.getVariables().forEach(variable -> fields.put(variable.getNameAsString(), variable.getType()));
            }
        }
        return fields;
    }

    private static final String REAL = "real";
    private static final String SUCCESSION = "sucesión";

    /** Cada operación de instancia ({@code selector/aridad}) con su clase: trivial, formato, sucesión o real. */
    Map<String, String> operations() {
        Map<String, String> kinds = new LinkedHashMap<>();
        for (MethodDeclaration method : type.getMethods()) {
            TrivialOperation operation = new TrivialOperation(type, method);
            if (operation.isOperation()) {
                kinds.put(operation.signature(), operation.kind().orElseGet(() -> tokenKind(method)));
            }
        }
        return kinds;
    }

    private String tokenKind(MethodDeclaration method) {
        Optional<Expression> returned = onlyReturned(method);
        if (returned.isEmpty() || !method.getParameters().isEmpty()) {
            return REAL;
        }
        if (isSuccession(returned.get())) {
            return SUCCESSION;
        }
        return isFormatCheck(returned.get()) ? "formato" : REAL;
    }

    /** {@code new Propio(campo ± literal, ...)}: cada argumento es un campo, o un campo más o menos un literal. */
    private boolean isSuccession(Expression expression) {
        if (!(expression instanceof ObjectCreationExpr creation)
                || !creation.getType().getNameAsString().equals(type.getNameAsString()) || creation.getArguments().isEmpty()) {
            return false;
        }
        Set<String> fields = fields().keySet();
        boolean steps = false;
        for (Expression argument : creation.getArguments()) {
            if (isField(argument, fields)) {
                continue;
            }
            if (argument instanceof BinaryExpr binary && (binary.getOperator() == BinaryExpr.Operator.PLUS
                    || binary.getOperator() == BinaryExpr.Operator.MINUS) && isField(binary.getLeft(), fields)
                    && binary.getRight() instanceof LiteralExpr) {
                steps = true;
                continue;
            }
            return false;
        }
        return steps;
    }

    /**
     * A4: un predicado sobre el formato de sus textos, con literales ({@code valor.matches("C-[0-9]+")},
     * {@code valor.startsWith("CORP-") && valor.length() > 6}); no usa parámetros ni calcula.
     */
    private boolean isFormatCheck(Expression expression) {
        Map<String, Type> fields = fields();
        boolean onlyFormat = expression.findAll(Node.class).stream().allMatch(node -> !(node instanceof Expression part)
                || part instanceof NameExpr name && isTextField(name.getNameAsString(), fields)
                || part instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                        && isTextField(access.getNameAsString(), fields)
                || part instanceof ThisExpr || part instanceof LiteralExpr || part instanceof EnclosedExpr
                || part instanceof UnaryExpr unary && unary.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT
                || part instanceof BinaryExpr binary && FORMAT_OPERATORS.contains(binary.getOperator())
                || part instanceof MethodCallExpr call && FORMAT_CALLS.contains(call.getNameAsString())
                        && call.getArguments().stream().allMatch(LiteralExpr.class::isInstance));
        return onlyFormat && !expression.findAll(MethodCallExpr.class).isEmpty();
    }

    private static boolean isTextField(String name, Map<String, Type> fields) {
        return fields.containsKey(name) && TEXT_TYPES.contains(simpleName(fields.get(name)));
    }

    private static boolean isField(Expression expression, Set<String> fields) {
        return expression instanceof NameExpr name && fields.contains(name.getNameAsString())
                || expression instanceof FieldAccessExpr access && access.getScope() instanceof ThisExpr
                        && fields.contains(access.getNameAsString());
    }

    private static Optional<Expression> onlyReturned(MethodDeclaration method) {
        return method.getBody().filter(body -> body.getStatements().size() == 1)
                .flatMap(body -> body.getStatement(0).toReturnStmt()).flatMap(ReturnStmt::getExpression)
                .map(OpaqueToken::unwrapped);
    }

    private static Expression unwrapped(Expression expression) {
        Expression current = expression;
        while (current instanceof EnclosedExpr enclosed) {
            current = enclosed.getInner();
        }
        return current;
    }

    private boolean isValueObject() {
        return !type.isEnumDeclaration() && new DeclaredStereotype(type).stereotype() == Stereotype.VALUE_OBJECT;
    }

    private boolean hasOwnConstants() {
        return type.getFields().stream().anyMatch(field -> field.isStatic() && field.getVariables().stream()
                .anyMatch(variable -> simpleName(variable.getType()).equals(type.getNameAsString())));
    }

    private boolean isIdentityType(Type written) {
        String name = simpleName(written);
        return IDENTITY_TYPES.contains(name) || opaqueDomainType.test(name);
    }

    /** El nombre simple de un tipo escrito ({@code java.lang.String} → {@code String}); sin argumentos de tipo. */
    static String simpleName(Type written) {
        if (written instanceof ClassOrInterfaceType named) {
            return named.getNameAsString();
        }
        return written.asString();
    }

    /** Los nombres de sus campos (para la evidencia y el léxico). */
    List<String> fieldNames() {
        return new ArrayList<>(fields().keySet());
    }

    @Override
    public String toString() {
        return type.getNameAsString() + " " + operations();
    }
}
