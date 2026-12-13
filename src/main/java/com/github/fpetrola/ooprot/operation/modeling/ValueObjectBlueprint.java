package com.github.fpetrola.ooprot.operation.modeling;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.github.fpetrola.ooprot.model.ClassName;
import com.github.fpetrola.ooprot.model.Stereotype;
import com.github.fpetrola.ooprot.operation.OperationRequest;
import com.github.fpetrola.ooprot.parser.DeclaredStereotype;
import com.github.fpetrola.ooprot.outcome.Rejection;
import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.parser.ParsedExpression;
import com.github.fpetrola.ooprot.parser.SnippetParser;
import com.github.fpetrola.ooprot.workspace.ChangeSet;
import com.github.fpetrola.ooprot.workspace.DomainSnapshot;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.utils.StringEscapeUtils;

/**
 * El value object que pidió el agente con {@code defineValueObject}: clase final, campos
 * {@code private final}, un constructor que valida las invariantes antes de asignar, sus operaciones,
 * constantes {@code public static final}, fábricas estáticas, y {@code equals}/{@code hashCode} por valor
 * generados (D-059).
 */
final class ValueObjectBlueprint {

    /** Tipos mutables que un value object no puede guardar (MUTABLE_VO_FIELD). */
    private static final Set<String> IMMUTABLE_TYPES = Set.of("byte", "short", "int", "long", "float", "double",
            "boolean", "char", "Byte", "Short", "Integer", "Long", "Float", "Double", "Boolean", "Character", "String",
            "BigDecimal", "BigInteger", "LocalDate", "LocalTime", "LocalDateTime", "Instant", "Duration", "Period",
            "ZonedDateTime", "OffsetDateTime", "OffsetTime", "Year", "YearMonth", "MonthDay", "ZoneId", "ZoneOffset",
            "DayOfWeek", "Month", "UUID", "Currency");

    private final NewClass target;
    private final List<FieldBlueprint> fields;
    private final List<ParsedExpression> invariants;
    private final List<MessageBlueprint> operations;
    private final List<Constant> constants;
    private final List<MessageBlueprint> factories;

    private ValueObjectBlueprint(NewClass target, List<FieldBlueprint> fields, List<ParsedExpression> invariants,
            List<MessageBlueprint> operations, List<Constant> constants, List<MessageBlueprint> factories) {
        this.target = target;
        this.fields = List.copyOf(fields);
        this.invariants = List.copyOf(invariants);
        this.operations = List.copyOf(operations);
        this.constants = List.copyOf(constants);
        this.factories = List.copyOf(factories);
    }

    static ValueObjectBlueprint from(OperationRequest request, SnippetParser parser) {
        NewClass target = NewClass.from(request, parser);
        List<FieldBlueprint> fields = request.objects("fields").stream()
                .map(field -> FieldBlueprint.field(field, parser)).toList();
        if (fields.isEmpty()) {
            throw new InvalidArgument("fields", "[]", "al menos un campo: un value object sin estado no representa un valor")
                    .exception();
        }
        if (fields.stream().map(FieldBlueprint::name).distinct().count() < fields.size()) {
            throw new InvalidArgument("fields", request.asJsonObject().get("fields").toString(), "campos con nombres distintos")
                    .exception();
        }
        return new ValueObjectBlueprint(target, fields,
                request.indexedTexts("invariants", parser::condition),
                MessageBlueprint.distinct(request.objects("operations").stream()
                        .map(operation -> MessageBlueprint.instanceMessage(operation, parser)).toList(), "operations"),
                request.objects("constants").stream().map(constant -> Constant.from(constant, parser)).toList(),
                request.objects("factories").stream()
                        .map(factory -> MessageBlueprint.factory(factory, parser, target.name().toString())).toList());
    }

    Optional<Rejection> verifyTarget(DomainSnapshot snapshot) {
        return target.verify(snapshot);
    }

    /**
     * {@code MUTABLE_VO_FIELD}: un campo que no es de un tipo inmutable conocido (E-080: lista de permitidos,
     * no de prohibidos), o una operación que asigna un campo. Son inmutables los primitivos y sus envoltorios,
     * {@code String}, {@code BigDecimal}, {@code BigInteger}, los de {@code java.time}, {@code UUID},
     * {@code Currency}, el propio value object y los value objects, records y enums del dominio. Un nombre
     * calificado, un tipo genérico, un arreglo o un concepto del dominio no lo son.
     */
    Optional<Rejection> verifyImmutability(DomainSnapshot snapshot) {
        for (FieldBlueprint field : fields) {
            String simpleName = field.typeName().substring(field.typeName().lastIndexOf('.') + 1);
            if (field.typeName().contains(".") && isImmutable(simpleName, snapshot)) {
                return Optional.of(qualifiedField(field.name().toString(), field.typeName(), simpleName));
            }
            if (!isImmutable(field.typeName(), snapshot)) {
                return Optional.of(mutableField(field.name().toString(), "es de tipo " + field.typeName()
                        + ", que no es un tipo inmutable conocido (primitivo, String, BigDecimal, java.time, value object o"
                        + " enum del dominio)"));
            }
        }
        Set<String> names = fields.stream().map(field -> field.name().toString()).collect(Collectors.toSet());
        for (MessageBlueprint operation : operations) {
            Optional<String> assigned = assignedField(operation.declaration(), names);
            if (assigned.isPresent()) {
                return Optional.of(mutableField(assigned.get(), "lo modifica la operación '" + operation.selector() + "'"));
            }
        }
        return Optional.empty();
    }

    private boolean isImmutable(String typeName, DomainSnapshot snapshot) {
        if (IMMUTABLE_TYPES.contains(typeName) || typeName.equals(target.name().toString())) {
            return true;
        }
        if (!typeName.matches("[A-Z][A-Za-z0-9_]*")) {
            return false;
        }
        return snapshot.inspect(new ClassName(typeName), type -> type.isEnumDeclaration() || type.isRecordDeclaration()
                || new DeclaredStereotype(type).stereotype() == Stereotype.VALUE_OBJECT).orElse(false);
    }

    private Rejection mutableField(String field, String problem) {
        return Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field + "' de " + target.name() + " " + problem
                        + ": un value object es inmutable.")
                .withSubcode("MUTABLE_VO_FIELD")
                .withEvidence(Map.of("class", target.name().toString(), "field", field))
                .requiring("Usar un tipo inmutable (List.copyOf en el constructor no alcanza: declarar un value object"
                        + " para la colección) y que cada operación devuelva un valor nuevo (new " + target.name()
                        + "(...)).")
                .notValid("Declarar el campo como no final.", "Modelarlo como concepto para poder mutarlo.");
    }

    /**
     * Un tipo inmutable escrito con su nombre calificado: la lista de permitidos mira el tipo escrito (E-080), así
     * que se rechaza, pero el mensaje pide el nombre simple (el servidor completa el import).
     */
    private Rejection qualifiedField(String field, String typeName, String simpleName) {
        return Rejection.of(RuleId.PRECONDITION_FAILED, "El campo '" + field + "' de " + target.name() + " es de tipo "
                        + typeName + ": escribir el tipo con su nombre simple, '" + simpleName
                        + "' (el servidor agrega el import).")
                .withSubcode("MUTABLE_VO_FIELD")
                .withEvidence(Map.of("class", target.name().toString(), "field", field, "type", typeName))
                .requiring("Reenviar defineValueObject con el campo '" + field + "' de tipo " + simpleName + ".")
                .notValid("Usar el nombre calificado del tipo.");
    }

    private static Optional<String> assignedField(MethodDeclaration method, Set<String> fields) {
        Set<String> parameters = method.getParameters().stream().map(parameter -> parameter.getNameAsString())
                .collect(Collectors.toSet());
        List<Expression> targets = new ArrayList<>();
        method.findAll(AssignExpr.class).forEach(assignment -> targets.add(assignment.getTarget()));
        method.findAll(UnaryExpr.class, unary -> unary.getOperator().isPrefix() != unary.getOperator().isPostfix()
                        && unary.getOperator() != UnaryExpr.Operator.LOGICAL_COMPLEMENT
                        && unary.getOperator() != UnaryExpr.Operator.MINUS && unary.getOperator() != UnaryExpr.Operator.PLUS
                        && unary.getOperator() != UnaryExpr.Operator.BITWISE_COMPLEMENT)
                .forEach(unary -> targets.add(unary.getExpression()));
        return targets.stream().map(target -> target.isFieldAccessExpr() && target.asFieldAccessExpr().getScope().isThisExpr()
                        ? Optional.of(target.asFieldAccessExpr().getNameAsString())
                        : target.toNameExpr().map(name -> name.getNameAsString()).filter(name -> !parameters.contains(name)))
                .flatMap(Optional::stream).filter(fields::contains).findFirst();
    }

    /** {@code ACCESSOR}: una operación que solo devuelve o guarda un campo. */
    Optional<Rejection> verifyNoAccessors() {
        ClassOrInterfaceDeclaration draft = target.draft(this::shape);
        return operations.stream().map(operation -> operation.accessorIn(draft)).flatMap(Optional::stream).findFirst();
    }

    ChangeSet transform(DomainSnapshot snapshot) {
        return target.create(snapshot, this::shape);
    }

    private void shape(ClassOrInterfaceDeclaration type) {
        constants.forEach(constant -> constant.addTo(type, target.name().toString()));
        fields.forEach(field -> field.addTo(type));
        type.addMember(constructor());
        operations.forEach(operation -> operation.addTo(type));
        factories.forEach(factory -> factory.addTo(type));
        type.addMember(valueEquality());
        type.addMember(valueHash());
    }

    private ConstructorDeclaration constructor() {
        ConstructorDeclaration constructor = new ConstructorDeclaration(target.name().toString());
        constructor.addModifier(Modifier.Keyword.PUBLIC);
        fields.forEach(field -> constructor.addParameter(field.asParameter()));
        BlockStmt body = new BlockStmt();
        for (ParsedExpression invariant : invariants) {
            String message = target.name() + ": no se cumple " + invariant;
            body.addStatement(new GeneratedCode("if (!(" + invariant + ")) { throw new IllegalArgumentException(\""
                    + StringEscapeUtils.escapeJava(message) + "\"); }").statement());
        }
        fields.forEach(field -> body.addStatement("this." + field.name() + " = " + field.name() + ";"));
        constructor.setBody(body);
        return constructor;
    }

    private MethodDeclaration valueEquality() {
        String comparisons = fields.stream()
                .map(field -> " && Objects.equals(this." + field.name() + ", comparado." + field.name() + ")")
                .collect(Collectors.joining());
        return (MethodDeclaration) new GeneratedCode("@Override public boolean equals(Object objeto) {"
                + " return objeto instanceof " + target.name() + " comparado" + comparisons + "; }").member();
    }

    private MethodDeclaration valueHash() {
        String values = fields.stream().map(field -> "this." + field.name()).collect(Collectors.joining(", "));
        return (MethodDeclaration) new GeneratedCode("@Override public int hashCode() {"
                + " return Objects.hash(" + values + "); }").member();
    }

    /** Una constante {@code public static final}: un valor con nombre ({@code CERO}). */
    private record Constant(String name, List<ParsedExpression> arguments) {

        static Constant from(OperationRequest request, SnippetParser parser) {
            String name = request.requiredText("name");
            if (!name.matches("[A-Z][A-Z0-9_]*")) {
                throw new InvalidArgument(request.pathOf("name"), name, "un nombre de constante en mayúsculas (CERO)")
                        .exception();
            }
            return new Constant(name, request.indexedTexts("args", parser::expression));
        }

        void addTo(ClassOrInterfaceDeclaration type, String valueObject) {
            String arguments = this.arguments.stream().map(Object::toString).collect(Collectors.joining(", "));
            type.addMember(new GeneratedCode("public static final " + valueObject + " " + name
                    + " = new " + valueObject + "(" + arguments + ");").member());
        }
    }
}
