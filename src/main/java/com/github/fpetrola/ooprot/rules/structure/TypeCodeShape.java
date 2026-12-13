package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NullLiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.type.PrimitiveType;
import com.github.javaparser.ast.type.Type;

/**
 * El reconocedor de un código de tipo ordinal (E-095), compartido por la regla {@code TYPE_CODE} y por el refactoring
 * {@code replaceTypeCodeWithState} (Fase 9b, paso 1): un value object (no enum) cuyo único dato es un entero
 * ({@code byte}, {@code short}, {@code int}, {@code long} o {@code char}); que se instancia solo en sus propias
 * constantes {@code static final} (al menos dos), así que el conjunto de valores es cerrado; y en el que alguna
 * operación (no la igualdad ni el constructor) compara el código por igualdad consigo mismo o con un literal, lo ordena
 * contra un literal o ramifica con un {@code switch} sobre él. No lo es si el entero es una cantidad (entra en
 * aritmética con algo que no es el código ni un literal, E-096). Determinístico; la regla y el refactoring ven lo mismo.
 */
public final class TypeCodeShape {

    private static final Set<String> INTEGRAL = Set.of("byte", "short", "int", "long", "char");
    private static final Set<String> EQUALITY_PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0", "compareTo/1");
    private static final Set<BinaryExpr.Operator> COMPARING = Set.of(BinaryExpr.Operator.EQUALS,
            BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
            BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS);
    private static final Set<BinaryExpr.Operator> ARITHMETIC = Set.of(BinaryExpr.Operator.PLUS,
            BinaryExpr.Operator.MINUS, BinaryExpr.Operator.MULTIPLY, BinaryExpr.Operator.DIVIDE,
            BinaryExpr.Operator.REMAINDER);

    private final String typeName;
    private final String codeField;
    private final Map<String, Expression> constantArguments;
    private final Map<String, String> comparisons;

    private TypeCodeShape(String typeName, String codeField, Map<String, Expression> constantArguments,
            Map<String, String> comparisons) {
        this.typeName = typeName;
        this.codeField = codeField;
        this.constantArguments = Collections.unmodifiableMap(new LinkedHashMap<>(constantArguments));
        this.comparisons = Collections.unmodifiableMap(new LinkedHashMap<>(comparisons));
    }

    /** La forma de código de tipo del tipo declarado, o vacío si no es un código de tipo. */
    public static Optional<TypeCodeShape> of(TypeDeclaration<?> declared) {
        if (declared.isEnumDeclaration() || new DeclaredStereotype(declared).stereotype() != Stereotype.VALUE_OBJECT) {
            return Optional.empty();
        }
        Optional<String> code = onlyIntegralField(declared);
        if (code.isEmpty()) {
            return Optional.empty();
        }
        Map<String, Expression> constants = constants(declared);
        if (constants.size() < 2 || instantiatedOutsideItsConstants(declared)) {
            return Optional.empty();
        }
        Map<String, String> comparisons = comparisons(declared, code.get());
        if (comparisons.isEmpty() || isQuantity(declared, code.get())) {
            return Optional.empty();
        }
        return Optional.of(new TypeCodeShape(declared.getNameAsString(), code.get(), constants, comparisons));
    }

    /**
     * Por qué el tipo no es un código de tipo, o vacío si lo es: la primera condición de {@link #of} que no se cumple,
     * con la expresión que la rompe cuando la hay (revisión de los pasos 1 a 7 de la 9b: el rechazo lo nombra).
     */
    public static Optional<String> whyNot(TypeDeclaration<?> declared) {
        if (declared.isEnumDeclaration()) {
            return Optional.of("es un enum");
        }
        if (new DeclaredStereotype(declared).stereotype() != Stereotype.VALUE_OBJECT) {
            return Optional.of("no es un value object (le falta la igualdad por valor o tiene estado mutable)");
        }
        Optional<String> code = onlyIntegralField(declared);
        if (code.isEmpty()) {
            return Optional.of("su único dato no es un entero");
        }
        if (constants(declared).size() < 2) {
            return Optional.of("no tiene al menos dos constantes static final de su propio tipo");
        }
        if (instantiatedOutsideItsConstants(declared)) {
            return Optional.of("se construye fuera de sus constantes: el conjunto de valores no es cerrado");
        }
        if (comparisons(declared, code.get()).isEmpty()) {
            return Optional.of("ninguna operación compara el código consigo mismo o con un literal");
        }
        return quantityUse(declared, code.get()).map(use -> "el código entra en aritmética con algo que no es el código"
                + " ni un literal entero, como una cantidad (E-096): " + use);
    }

    /** El nombre simple del value object. */
    public String typeName() {
        return typeName;
    }

    /** El nombre del único dato, el código. */
    public String codeField() {
        return codeField;
    }

    /** Los nombres de las constantes, en el orden en que se declaran. */
    public List<String> constants() {
        return List.copyOf(constantArguments.keySet());
    }

    /**
     * El argumento con que cada constante construye el código ({@code new EstadoEnvio(2)} da {@code 2}), sin plegar;
     * {@code null} como texto si la construcción no tiene exactamente un argumento.
     */
    public Map<String, Expression> constantArguments() {
        return constantArguments;
    }

    /** Cada comparación o {@code switch} sobre el código en una operación, con el método donde está. */
    public Map<String, String> comparisons() {
        return comparisons;
    }

    /** El nombre del único dato de instancia, si es un entero. */
    private static Optional<String> onlyIntegralField(TypeDeclaration<?> declared) {
        List<String> names = new ArrayList<>();
        List<Type> types = new ArrayList<>();
        if (declared instanceof RecordDeclaration record) {
            for (Parameter component : record.getParameters()) {
                names.add(component.getNameAsString());
                types.add(component.getType());
            }
        }
        for (FieldDeclaration field : declared.getFields()) {
            if (!field.isStatic()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    names.add(variable.getNameAsString());
                    types.add(variable.getType());
                }
            }
        }
        if (names.size() != 1 || !(types.getFirst() instanceof PrimitiveType primitive)
                || !INTEGRAL.contains(primitive.asString())) {
            return Optional.empty();
        }
        return Optional.of(names.getFirst());
    }

    /**
     * Las constantes {@code static final} del propio tipo que se inicializan con {@code new Tipo(...)}, con el argumento
     * de la construcción ({@code NullLiteralExpr} si no tiene exactamente uno).
     */
    private static Map<String, Expression> constants(TypeDeclaration<?> declared) {
        Map<String, Expression> constants = new LinkedHashMap<>();
        for (FieldDeclaration field : declared.getFields()) {
            if (field.isStatic() && field.isFinal()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    Expression initializer = variable.getInitializer().orElse(null);
                    if (isOwnCreation(declared, initializer)) {
                        ObjectCreationExpr creation = initializer.asObjectCreationExpr();
                        constants.put(variable.getNameAsString(), creation.getArguments().size() == 1
                                ? creation.getArgument(0) : new NullLiteralExpr());
                    }
                }
            }
        }
        return constants;
    }

    private static boolean instantiatedOutsideItsConstants(TypeDeclaration<?> declared) {
        return declared.findAll(ObjectCreationExpr.class).stream()
                .filter(creation -> isOwnCreation(declared, creation))
                .anyMatch(creation -> !isConstantInitializer(declared, creation));
    }

    private static boolean isConstantInitializer(TypeDeclaration<?> declared, ObjectCreationExpr creation) {
        return creation.getParentNode().filter(VariableDeclarator.class::isInstance)
                .flatMap(Node::getParentNode).filter(FieldDeclaration.class::isInstance).map(FieldDeclaration.class::cast)
                .filter(field -> field.isStatic() && field.isFinal() && field.getParentNode().orElse(null) == declared)
                .isPresent();
    }

    private static boolean isOwnCreation(TypeDeclaration<?> declared, Expression expression) {
        return expression instanceof ObjectCreationExpr creation && creation.getAnonymousClassBody().isEmpty()
                && creation.getType().getNameAsString().equals(declared.getNameAsString());
    }

    /** Cada comparación o {@code switch} sobre el código en una operación, con el método donde está. */
    private static Map<String, String> comparisons(TypeDeclaration<?> declared, String code) {
        Map<String, String> found = new LinkedHashMap<>();
        for (MethodDeclaration method : declared.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (EQUALITY_PROTOCOL.contains(signature) || shadows(method, code)) {
                continue;
            }
            for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
                if (comparesTheCode(binary, code)) {
                    found.putIfAbsent(binary.toString(), method.getNameAsString());
                }
            }
            for (SwitchStmt switchStmt : method.findAll(SwitchStmt.class)) {
                if (isCode(switchStmt.getSelector(), code)) {
                    found.putIfAbsent("switch (" + switchStmt.getSelector() + ")", method.getNameAsString());
                }
            }
            for (SwitchExpr switchExpr : method.findAll(SwitchExpr.class)) {
                if (isCode(switchExpr.getSelector(), code)) {
                    found.putIfAbsent("switch (" + switchExpr.getSelector() + ")", method.getNameAsString());
                }
            }
        }
        return found;
    }

    /**
     * La igualdad del código con el código o con un literal ({@code siguiente.etapa == etapa + 1}, {@code etapa == 3}),
     * o el orden del código contra un literal ({@code etapa >= 2}). El orden entre dos códigos sin literales
     * ({@code nivel > otra.nivel}) es una escala ordenada: no cuenta.
     */
    private static boolean comparesTheCode(BinaryExpr binary, String code) {
        if (!COMPARING.contains(binary.getOperator()) || !isCodeOrLiteral(binary.getLeft(), code)
                || !isCodeOrLiteral(binary.getRight(), code)
                || !(isCode(binary.getLeft(), code) || isCode(binary.getRight(), code))) {
            return false;
        }
        boolean equality = binary.getOperator() == BinaryExpr.Operator.EQUALS
                || binary.getOperator() == BinaryExpr.Operator.NOT_EQUALS;
        return equality || hasLiteral(binary.getLeft()) || hasLiteral(binary.getRight());
    }

    private static boolean hasLiteral(Expression expression) {
        return isIntegralLiteral(expression) || expression.findFirst(Expression.class, TypeCodeShape::isIntegralLiteral).isPresent();
    }

    /**
     * El código es una cantidad (E-096): en algún método que no es de igualdad entra en aritmética con algo que no es
     * el código ni un literal ({@code importe * porcentaje / 100}).
     */
    private static boolean isQuantity(TypeDeclaration<?> declared, String code) {
        return quantityUse(declared, code).isPresent();
    }

    /** La primera expresión aritmética que usa el código como cantidad, con su método. */
    private static Optional<String> quantityUse(TypeDeclaration<?> declared, String code) {
        for (MethodDeclaration method : declared.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (EQUALITY_PROTOCOL.contains(signature) || shadows(method, code)) {
                continue;
            }
            for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
                if (ARITHMETIC.contains(binary.getOperator())
                        && (isCode(binary.getLeft(), code) && !isCodeOrLiteral(binary.getRight(), code)
                                || isCode(binary.getRight(), code) && !isCodeOrLiteral(binary.getLeft(), code))) {
                    return Optional.of(binary + " en " + method.getNameAsString());
                }
            }
        }
        return Optional.empty();
    }

    private static boolean shadows(MethodDeclaration method, String code) {
        return method.getParameters().stream().anyMatch(parameter -> parameter.getNameAsString().equals(code))
                || method.findAll(VariableDeclarator.class).stream().anyMatch(local -> local.getNameAsString().equals(code));
    }

    /** El código (de este objeto o de otro del tipo), entre paréntesis, negado u operado con otro código o un literal. */
    private static boolean isCode(Expression expression, String code) {
        return switch (expression) {
            case NameExpr name -> name.getNameAsString().equals(code);
            case FieldAccessExpr access -> access.getNameAsString().equals(code);
            case MethodCallExpr call -> call.getNameAsString().equals(code) && call.getArguments().isEmpty();
            case EnclosedExpr enclosed -> isCode(enclosed.getInner(), code);
            case UnaryExpr unary -> isCode(unary.getExpression(), code);
            case BinaryExpr binary -> ARITHMETIC.contains(binary.getOperator())
                    && isCodeOrLiteral(binary.getLeft(), code) && isCodeOrLiteral(binary.getRight(), code)
                    && (isCode(binary.getLeft(), code) || isCode(binary.getRight(), code));
            default -> false;
        };
    }

    private static boolean isCodeOrLiteral(Expression expression, String code) {
        return isCode(expression, code) || isIntegralLiteral(expression);
    }

    private static boolean isIntegralLiteral(Expression expression) {
        return switch (expression) {
            case IntegerLiteralExpr ignored -> true;
            case LongLiteralExpr ignored -> true;
            case CharLiteralExpr ignored -> true;
            case EnclosedExpr enclosed -> isIntegralLiteral(enclosed.getInner());
            case UnaryExpr unary -> isIntegralLiteral(unary.getExpression());
            default -> false;
        };
    }
}
