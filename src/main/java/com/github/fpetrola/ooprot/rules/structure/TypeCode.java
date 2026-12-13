package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.rules.ClassRule;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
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
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.SwitchExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.SwitchStmt;
import com.github.javaparser.ast.type.PrimitiveType;
import com.github.javaparser.ast.type.Type;

/**
 * {@code TYPE_CODE}: un value object que es un código de tipo con nombres (E-095, corrida real de la Fase 6, D-090).
 * Lo es cuando, a la vez: su único dato es un entero ({@code byte}, {@code short}, {@code int}, {@code long} o
 * {@code char}); se instancia solo en sus propias constantes {@code static final} (al menos dos) y en ningún otro lugar
 * de la clase, así que el conjunto de valores es cerrado; y alguna operación (no la igualdad ni el constructor, donde
 * viven las invariantes) compara el código por igualdad consigo mismo o con un literal
 * ({@code siguiente.etapa != etapa + 1}, {@code etapa == 3}), lo ordena contra un literal ({@code etapa >= 2}) o
 * ramifica con un {@code switch} sobre él. Los casos son números que se comparan, no objetos con comportamiento propio.
 * Determinística. Severidad {@code human_review} (decisión del usuario, D-090): viaja en {@code signals[]} y no
 * bloquea hasta que existan roles y State (Fase 9), porque el MVP no tiene cómo escribir el polimorfismo que pide.
 * Desde la Fase 9a el {@code required} y la sugerencia apuntan a la forma manual de State ({@code defineRole} más
 * {@code addImplementor} y el estado interno reasignable, D-091); sigue siendo señal hasta la Fase 9b
 * ({@code replaceTypeCodeWithState}), cuando pasa a {@code error} (D-095).
 *
 * <p>No cuentan (casos legítimos vecinos): constantes que varían solo en datos ({@code Urgencia} con su recargo,
 * {@code Movilidad} con su carga máxima, L-014); un entero que es una cantidad, porque entra en aritmética con un
 * parámetro u otro valor ({@code Descuento.aplicadoA}: {@code importe * porcentaje / 100}, E-096); una escala ordenada
 * que solo compara el orden entre sus valores ({@code Prioridad}: {@code nivel > otra.nivel}); y los value objects que
 * construyen valores nuevos ({@code Cantidad.sumar}, {@code Mes.siguiente}): su conjunto no es cerrado.
 *
 * <p><b>Evasión más barata</b> (E-095, abierta en esa parte): abrir el conjunto con una fábrica o una operación que
 * construya el código, usar {@code Integer} o {@code Integer.compare}, agregar un segundo campo de adorno, dejar las
 * instancias en un concepto, o cambiar el entero por un {@code String} (E-009); los ataca {@code TYPE_DISPATCH}
 * (Fase 8).
 */
public final class TypeCode implements ClassRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("TYPE_CODE"),
            "Un value object no es un código de tipo: un entero de valores cerrados (sus constantes) que se compara"
                    + " consigo mismo o con un literal.",
            Scope.CLASS, Severity.HUMAN_REVIEW, RuleKind.DETERMINISTIC,
            "E-095: abrir el conjunto con una fábrica, usar Integer o Integer.compare, agregar un campo de adorno o"
                    + " cambiar el entero por un String (E-009); los ataca TYPE_DISPATCH en la Fase 8.");

    private static final Set<String> INTEGRAL = Set.of("byte", "short", "int", "long", "char");
    private static final Set<String> EQUALITY_PROTOCOL = Set.of("equals/1", "hashCode/0", "toString/0", "compareTo/1");
    private static final Set<BinaryExpr.Operator> COMPARING = Set.of(BinaryExpr.Operator.EQUALS,
            BinaryExpr.Operator.NOT_EQUALS, BinaryExpr.Operator.LESS, BinaryExpr.Operator.GREATER,
            BinaryExpr.Operator.LESS_EQUALS, BinaryExpr.Operator.GREATER_EQUALS);
    private static final Set<BinaryExpr.Operator> ARITHMETIC = Set.of(BinaryExpr.Operator.PLUS,
            BinaryExpr.Operator.MINUS, BinaryExpr.Operator.MULTIPLY, BinaryExpr.Operator.DIVIDE,
            BinaryExpr.Operator.REMAINDER);

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(InspectedType type) {
        List<Violation> violations = new ArrayList<>();
        for (TypeDeclaration<?> declared : type.declaredTypes()) {
            if (!declared.isEnumDeclaration() && new DeclaredStereotype(declared).stereotype() == Stereotype.VALUE_OBJECT) {
                typeCode(type, declared).ifPresent(violations::add);
            }
        }
        return violations;
    }

    private Optional<Violation> typeCode(InspectedType type, TypeDeclaration<?> declared) {
        Optional<String> code = onlyIntegralField(declared);
        if (code.isEmpty()) {
            return Optional.empty();
        }
        List<String> constants = constants(declared);
        if (constants.size() < 2 || instantiatedOutsideItsConstants(declared)) {
            return Optional.empty();
        }
        Map<String, String> comparisons = comparisons(declared, code.get());
        if (comparisons.isEmpty() || isQuantity(declared, code.get())) {
            return Optional.empty();
        }
        String name = declared.getNameAsString();
        Map.Entry<String, String> first = comparisons.entrySet().iterator().next();
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("valueObject", name);
        evidence.put("code", code.get());
        evidence.put("constants", constants);
        evidence.put("comparisons", comparisons);
        return Optional.of(type.violation(DESCRIPTION, "El value object '" + name + "' es un código de tipo: su único"
                        + " dato, '" + code.get() + "', es un entero que solo toma los valores de sus constantes ("
                        + String.join(", ", constants) + "), y el código se compara en `" + first.getKey() + "` ("
                        + first.getValue() + "). Cada caso es un número, no un objeto con su comportamiento: lo que"
                        + " cambia de un caso a otro lo decide quien pregunta.")
                .withSubcode("ORDINAL_CONSTANTS").inMember(type.isMain(declared) ? "" : name)
                .withEvidence(evidence)
                .requiring("Que cada caso sea un objeto con el comportamiento de su caso (el patrón State): el rol de"
                        + " estado con defineRole (lo que cambia de un caso a otro, por ejemplo siguiente()); un concepto"
                        + " por caso, sin colaboradores si no tiene datos, que cumple el rol con addImplementor; y en quien"
                        + " guardaba el código, un estado interno del tipo del rol (internal, initial: new CasoInicial()) que"
                        + " cambia con estado = estado.siguiente(). El refactoring automático (replaceTypeCodeWithState)"
                        + " todavía no está disponible. Si los casos solo difieren en datos, que el value object guarde"
                        + " ese dato (un recargo, una carga máxima) en lugar de un número que se compara.")
                .notValid("cambiar el entero por un String, un enum o un boolean",
                        "abrir el conjunto con una fábrica que construya el código desde un parámetro",
                        "esconder la comparación en un método privado o en otra clase")
                .suggesting("defineRole", name, "Un rol de estado y un implementador por caso (addImplementor), cada uno"
                        + " con su comportamiento."));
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

    /** Las constantes {@code static final} del propio tipo que se inicializan con {@code new Tipo(...)}. */
    private static List<String> constants(TypeDeclaration<?> declared) {
        List<String> constants = new ArrayList<>();
        for (FieldDeclaration field : declared.getFields()) {
            if (field.isStatic() && field.isFinal()) {
                for (VariableDeclarator variable : field.getVariables()) {
                    if (isOwnCreation(declared, variable.getInitializer().orElse(null))) {
                        constants.add(variable.getNameAsString());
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
        return isIntegralLiteral(expression) || expression.findFirst(Expression.class, TypeCode::isIntegralLiteral).isPresent();
    }

    /**
     * El código es una cantidad (E-096): en algún método que no es de igualdad entra en aritmética con algo que no es
     * el código ni un literal ({@code importe * porcentaje / 100}).
     */
    private static boolean isQuantity(TypeDeclaration<?> declared, String code) {
        for (MethodDeclaration method : declared.getMethods()) {
            String signature = method.getNameAsString() + "/" + method.getParameters().size();
            if (EQUALITY_PROTOCOL.contains(signature) || shadows(method, code)) {
                continue;
            }
            for (BinaryExpr binary : method.findAll(BinaryExpr.class)) {
                if (ARITHMETIC.contains(binary.getOperator())
                        && (isCode(binary.getLeft(), code) && !isCodeOrLiteral(binary.getRight(), code)
                                || isCode(binary.getRight(), code) && !isCodeOrLiteral(binary.getLeft(), code))) {
                    return true;
                }
            }
        }
        return false;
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
