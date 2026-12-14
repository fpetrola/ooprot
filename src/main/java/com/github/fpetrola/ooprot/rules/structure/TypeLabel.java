package com.github.fpetrola.ooprot.rules.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.github.fpetrola.ooprot.outcome.RuleId;
import com.github.fpetrola.ooprot.outcome.Severity;
import com.github.fpetrola.ooprot.rules.InspectedType;
import com.github.fpetrola.ooprot.rules.ModelRule;
import com.github.fpetrola.ooprot.rules.RuleDescription;
import com.github.fpetrola.ooprot.rules.RuleKind;
import com.github.fpetrola.ooprot.rules.Scope;
import com.github.fpetrola.ooprot.rules.Violation;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.CharLiteralExpr;
import com.github.javaparser.ast.expr.DoubleLiteralExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.IntegerLiteralExpr;
import com.github.javaparser.ast.expr.LongLiteralExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithImplements;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;

/**
 * {@code TYPE_FLAG/TYPE_LABEL} (Fase 9b, paso 13, D-119): un mensaje de un rol que todos sus implementadores (dos o más)
 * contestan con una constante no booleana, distinta en cada uno y sin usar los parámetros, es una etiqueta de tipo: el
 * cliente la compara para decidir afuera (E-111, {@code medio.nombre(importe).equals("tarjeta")}; del lado del rol,
 * E-113, {@code return Categoria.TARJETA;}). Las constantes que reconoce son un literal de texto, carácter o número y
 * una constante estática con nombre en mayúsculas ({@code Categoria.TARJETA}). Determinística.
 *
 * <p>Severidad {@code human_review}, como {@code CONSTANT_ANSWER} (D-104 definitiva, P-24): lo que bloquea es comparar
 * la etiqueta ({@code TYPE_DISPATCH/LABEL_COMPARISON}, tramo 8a). Desde el tramo 8a reconoce también las constantes que
 * pliega {@code ConstantAnswer} ({@code "tar" + "jeta"}, E-118, D-137). El objeto nulo legítimo ({@code admite(importe) { return true; }}) queda afuera por ser booleano; un mensaje
 * que todos contestan igual no distingue tipos.
 *
 * <p><b>Evasión más barata</b>: una constante que no reconoce (un cálculo, {@code String.valueOf(1)}, una constante en
 * minúsculas) o un implementador que contesta lo mismo que otro; el despacho del consumidor es {@code TYPE_DISPATCH}
 * (Fase 8).
 */
public final class TypeLabel implements ModelRule {

    private static final RuleDescription DESCRIPTION = new RuleDescription(new RuleId("TYPE_FLAG"),
            "Los implementadores de un rol no contestan un mensaje con una constante distinta cada uno: sería una"
                    + " etiqueta para preguntarles el tipo.",
            Scope.MODEL, Severity.HUMAN_REVIEW, RuleKind.DETERMINISTIC,
            "Un cálculo con el estado o dos implementadores con la misma respuesta; comparar la etiqueta lo rechaza"
                    + " TYPE_DISPATCH/LABEL_COMPARISON.");

    private static final Set<String> BOOLEANS = Set.of("boolean", "Boolean", "java.lang.Boolean", "void");

    @Override
    public RuleDescription description() {
        return DESCRIPTION;
    }

    @Override
    public List<Violation> check(List<InspectedType> model) {
        List<Violation> violations = new ArrayList<>();
        for (InspectedType roleType : model) {
            for (TypeDeclaration<?> declared : roleType.declaredTypes()) {
                if (declared instanceof ClassOrInterfaceDeclaration role && role.isInterface()) {
                    violations.addAll(labelsOf(role, implementorsOf(role.getNameAsString(), model)));
                }
            }
        }
        return violations;
    }

    private record Implementor(InspectedType type, TypeDeclaration<?> declaration) {
    }

    private static List<Implementor> implementorsOf(String role, List<InspectedType> model) {
        List<Implementor> implementors = new ArrayList<>();
        for (InspectedType type : model) {
            for (TypeDeclaration<?> declared : type.declaredTypes()) {
                boolean isInterface = declared instanceof ClassOrInterfaceDeclaration declaration && declaration.isInterface();
                if (!isInterface && declared instanceof NodeWithImplements<?> implementing && implementing
                        .getImplementedTypes().stream().anyMatch(found -> found.getNameAsString().equals(role))) {
                    implementors.add(new Implementor(type, declared));
                }
            }
        }
        return implementors;
    }

    private static List<Violation> labelsOf(ClassOrInterfaceDeclaration role, List<Implementor> implementors) {
        List<Violation> violations = new ArrayList<>();
        if (implementors.size() < 2) {
            return violations;
        }
        for (MethodDeclaration message : role.getMethods()) {
            if (message.isStatic() || message.isDefault() || BOOLEANS.contains(message.getType().asString())) {
                continue;
            }
            Map<Implementor, String> answers = new LinkedHashMap<>();
            for (Implementor implementor : implementors) {
                answerOf(implementor.declaration(), message).ifPresent(answer -> answers.put(implementor, answer));
            }
            if (answers.size() == implementors.size() && new LinkedHashSet<>(answers.values()).size() == answers.size()) {
                answers.forEach((implementor, answer) -> violations.add(label(role, message, implementor, answer,
                        answers)));
            }
        }
        return violations;
    }

    /**
     * La constante con que el implementador contesta el mensaje: el cuerpo es solo {@code return constante;}, o una
     * constante que {@link ConstantAnswer} pliega sin usar los parámetros ({@code "tar" + "jeta"}, E-118, D-137).
     */
    public static Optional<String> answerOf(TypeDeclaration<?> implementor, MethodDeclaration message) {
        List<MethodDeclaration> methods = implementor.getMethodsByName(message.getNameAsString()).stream()
                .filter(method -> !method.isStatic() && method.getParameters().size() == message.getParameters().size())
                .toList();
        if (methods.size() != 1) {
            return Optional.empty();
        }
        Optional<Statement> only = methods.getFirst().getBody().map(BlockStmt::getStatements)
                .filter(statements -> statements.size() == 1).map(statements -> statements.get(0));
        Optional<String> written = only.filter(Statement::isReturnStmt)
                .flatMap(statement -> ((ReturnStmt) statement).getExpression())
                .filter(TypeLabel::isConstant).map(Expression::toString);
        return written.isPresent() ? written
                : new ConstantAnswer(implementor).constantIgnoringParameters(methods.getFirst());
    }

    private static boolean isConstant(Expression expression) {
        Expression value = expression;
        while (value instanceof EnclosedExpr enclosed) {
            value = enclosed.getInner();
        }
        return value instanceof StringLiteralExpr || value instanceof CharLiteralExpr
                || value instanceof IntegerLiteralExpr || value instanceof LongLiteralExpr
                || value instanceof DoubleLiteralExpr
                || value instanceof FieldAccessExpr access && access.getScope() instanceof NameExpr scope
                        && Character.isUpperCase(scope.getNameAsString().charAt(0))
                        && access.getNameAsString().matches("[A-Z][A-Z0-9_]*");
    }

    private static Violation label(ClassOrInterfaceDeclaration role, MethodDeclaration message, Implementor implementor,
            String answer, Map<Implementor, String> answers) {
        String selector = message.getNameAsString();
        String member = selector + "/" + message.getParameters().size();
        Map<String, Object> labels = new LinkedHashMap<>();
        answers.forEach((each, value) -> labels.put(each.declaration().getNameAsString(), value));
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("class", implementor.type().toString());
        evidence.put("role", role.getNameAsString());
        evidence.put("member", member);
        evidence.put("answer", answer);
        evidence.put("labels", labels);
        return implementor.type().violation(DESCRIPTION, "Cada implementador de " + role.getNameAsString()
                        + " contesta '" + selector + "' con una constante distinta (" + implementor.declaration()
                        .getNameAsString() + ": " + answer + ") sin usar lo que recibe: si quien lo envía la compara para"
                        + " decidir, es una etiqueta para preguntar qué clase de objeto es.", evidence)
                .withSubcode("TYPE_LABEL").inMember(member)
                .requiring("Revisar quién envía '" + selector + "' y para qué. Si compara la respuesta para decidir,"
                        + " replaceConditionalWithPolymorphism con la clase, el método y el colaborador pasa esa decisión"
                        + " al rol, con una versión por implementador; después, removeMethod quita '" + selector
                        + "' si quedó sin emisores. Si la respuesta es un dato legítimo de cada caso, que lo confirme una"
                        + " persona.")
                .notValid("contestar con un cálculo que siempre da lo mismo", "agregar un parámetro que no se usa")
                .suggesting("replaceConditionalWithPolymorphism", role.getNameAsString(),
                        "Que el rol haga lo que hoy decide el que compara la etiqueta.");
    }
}
